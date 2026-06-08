package com.thrAIce.mvp.auth.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class AdminTokenService {
	private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
	};
	private static final String TOKEN_TYPE = "THRAICE_ADMIN";
	private final ObjectMapper objectMapper = new ObjectMapper();

	private final String hmacSecret;
	private final String issuer;
	private final Duration ttl;
	private static final String DEFAULT_ADMIN_TYPE = "GLOBAL_ADMIN";

	public AdminTokenService(
			@Value("${thraice.auth.admin.token.hmac-secret:}") String hmacSecret,
			@Value("${thraice.auth.admin.token.issuer:thraice-local}") String issuer,
			@Value("${thraice.auth.admin.token.ttl:PT12H}") String ttl
	) {
		this.hmacSecret = hmacSecret;
		this.issuer = issuer;
		this.ttl = Duration.parse(ttl);
	}

	public String issueToken(UUID principalId,
							 String username,
							 String displayName,
							 String adminType,
							 Collection<UUID> allowedProjectIds,
							 boolean mock,
							 Collection<String> roles) {
		if (hmacSecret == null || hmacSecret.isBlank()) {
			throw new IllegalStateException("Admin token signing secret is not configured");
		}

		Instant now = Instant.now();
		Instant expiresAt = now.plus(ttl);
		Map<String, Object> header = Map.of(
				"alg", "HS256",
				"typ", "JWT"
		);
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("iss", issuer);
		payload.put("sub", principalId.toString());
		payload.put("username", username);
		payload.put("displayName", displayName);
		payload.put("adminType", adminType == null || adminType.isBlank() ? DEFAULT_ADMIN_TYPE : adminType);
		payload.put("allowedProjectIds", allowedProjectIds == null ? List.of() : List.copyOf(allowedProjectIds).stream().map(UUID::toString).toList());
		payload.put("roles", List.copyOf(roles));
		payload.put("principalType", TOKEN_TYPE);
		payload.put("mock", mock);
		payload.put("iat", now.getEpochSecond());
		payload.put("exp", expiresAt.getEpochSecond());
		payload.put("jti", UUID.randomUUID().toString());

		String headerB64 = encodeJson(header);
		String payloadB64 = encodeJson(payload);
		String signingInput = headerB64 + "." + payloadB64;
		String sigB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(hmacSha256(signingInput.getBytes(StandardCharsets.US_ASCII)));
		return signingInput + "." + sigB64;
	}

	public AdminAuthentication authenticate(String token) {
		Map<String, Object> payload = verifyAndDecode(token);
		String principalType = stringClaim(payload, "principalType", true);
		if (!TOKEN_TYPE.equals(principalType)) {
			throw new TokenVerificationException("Unsupported token type");
		}
		if (!issuer.equals(stringClaim(payload, "iss", true))) {
			throw new TokenVerificationException("Invalid token issuer");
		}

		long now = Instant.now().getEpochSecond();
		Long exp = longClaim(payload, "exp", true);
		if (exp == null || exp <= now) {
			throw new TokenVerificationException("Token expired");
		}

		UUID principalId = uuidClaim(payload, "sub", true);
		String username = stringClaim(payload, "username", true);
		String displayName = stringClaim(payload, "displayName", true);
		String adminType = stringClaim(payload, "adminType", false);
		if (adminType.isBlank()) {
			adminType = DEFAULT_ADMIN_TYPE;
		}
		List<UUID> allowedProjectIds = uuidListClaim(payload, "allowedProjectIds");
		boolean mock = booleanClaim(payload, "mock", false);
		List<String> roles = stringListClaim(payload, "roles");
		if (!roles.contains("ROLE_ADMIN")) {
			throw new TokenVerificationException("Token does not grant admin access");
		}

		return new AdminAuthentication(
				principalId,
				username,
				displayName,
				adminType,
				allowedProjectIds,
				mock,
				roles.stream().map(SimpleGrantedAuthority::new).toList()
		);
	}

	public Instant expiresAt() {
		return Instant.now().plus(ttl);
	}

	private Map<String, Object> verifyAndDecode(String token) {
		if (hmacSecret == null || hmacSecret.isBlank()) {
			throw new TokenVerificationException("Admin token verification is not configured");
		}

		String[] parts = token.split("\\.");
		if (parts.length != 3) {
			throw new TokenVerificationException("Invalid token format");
		}

		String signingInput = parts[0] + "." + parts[1];
		String expectedB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(hmacSha256(signingInput.getBytes(StandardCharsets.US_ASCII)));
		if (!constantTimeEquals(expectedB64, parts[2])) {
			throw new TokenVerificationException("Token signature invalid");
		}

		try {
			String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
			Map<String, Object> header = objectMapper.readValue(headerJson, MAP_TYPE);
			if (!"HS256".equals(header.get("alg"))) {
				throw new TokenVerificationException("Unsupported token algorithm");
			}

			String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
			return objectMapper.readValue(payloadJson, MAP_TYPE);
		} catch (TokenVerificationException e) {
			throw e;
		} catch (Exception e) {
			throw new TokenVerificationException("Token payload invalid", e);
		}
	}

	private String encodeJson(Map<String, Object> value) {
		try {
			byte[] bytes = objectMapper.writeValueAsBytes(value);
			return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		} catch (Exception e) {
			throw new IllegalStateException("Could not encode admin token", e);
		}
	}

	private byte[] hmacSha256(byte[] data) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return mac.doFinal(data);
		} catch (Exception e) {
			throw new IllegalStateException("Could not sign admin token", e);
		}
	}

	private boolean constantTimeEquals(String a, String b) {
		if (a == null || b == null || a.length() != b.length()) {
			return false;
		}
		int diff = 0;
		for (int i = 0; i < a.length(); i++) {
			diff |= a.charAt(i) ^ b.charAt(i);
		}
		return diff == 0;
	}

	private String stringClaim(Map<String, Object> claims, String key, boolean required) {
		Object value = claims.get(key);
		if (value instanceof String s && !s.isBlank()) {
			return s;
		}
		if (required) {
			throw new TokenVerificationException("Missing claim: " + key);
		}
		return "";
	}

	private UUID uuidClaim(Map<String, Object> claims, String key, boolean required) {
		String value = stringClaim(claims, key, required);
		if (value.isBlank()) {
			return null;
		}
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException e) {
			throw new TokenVerificationException("Invalid UUID claim: " + key);
		}
	}

	private @Nullable Long longClaim(Map<String, Object> claims, String key, boolean required) {
		Object value = claims.get(key);
		if (value instanceof Number number) {
			return number.longValue();
		}
		if (required) {
			throw new TokenVerificationException("Missing claim: " + key);
		}
		return null;
	}

	private boolean booleanClaim(Map<String, Object> claims, String key, boolean defaultValue) {
		Object value = claims.get(key);
		if (value instanceof Boolean bool) {
			return bool;
		}
		return defaultValue;
	}

	private List<String> stringListClaim(Map<String, Object> claims, String key) {
		Object value = claims.get(key);
		if (value instanceof Collection<?> collection) {
			return collection.stream().map(String::valueOf).toList();
		}
		throw new TokenVerificationException("Missing claim: " + key);
	}

	private List<UUID> uuidListClaim(Map<String, Object> claims, String key) {
		Object value = claims.get(key);
		if (!(value instanceof Collection<?> collection)) {
			return List.of();
		}
		return collection.stream().map(String::valueOf).map(v -> {
			try {
				return UUID.fromString(v);
			} catch (IllegalArgumentException ex) {
				throw new TokenVerificationException("Invalid UUID claim in list: " + key);
			}
		}).toList();
	}

	public static final class TokenVerificationException extends RuntimeException {
		public TokenVerificationException(String message) {
			super(message);
		}

		public TokenVerificationException(String message, Throwable cause) {
			super(message, cause);
		}
	}
}



