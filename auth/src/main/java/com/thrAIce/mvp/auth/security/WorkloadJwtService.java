package com.thrAIce.mvp.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Service for issuing and validating agent JWTs with standardized RFC 7519 claims
 */
@Service
@Slf4j
public class WorkloadJwtService {

	@Value("${thraice.auth.jwt.hmac-secret:}")
	private String jwtSecret;

	@Value("${thraice.auth.jwt.issuer:thrAIce}")
	private String issuer;

	@Value("${thraice.auth.jwt.audience:thrAIce-gateway}")
	private String audience;

	/**
	 * Issue JWT for agent with standardized claims (RFC 7519 compliant)
	 */
	public String issueAgentToken(
			UUID agentId,
			UUID projectId,
			String agentName,
			List<String> roles,
			int expirationSeconds
	) {
		if (jwtSecret == null || jwtSecret.isBlank()) {
			throw new IllegalStateException("JWT signing secret is not configured");
		}

		Instant now = Instant.now();
		Instant expiration = now.plusSeconds(expirationSeconds);

		return Jwts.builder().issuer(issuer).subject(agentId.toString())
                .setAudience(audience).issuedAt(Date.from(now)).expiration(Date.from(expiration))

				// Custom claims (thrAIce-specific)
				.claim("project_id", projectId.toString())
				.claim("agent_id", agentId.toString())
				.claim("agent_name", agentName)
				.claim("roles", roles != null ? roles : List.of())
				.claim("token_type", "agent")

				.signWith(getSigningKey(), SignatureAlgorithm.HS256)
				.compact();
	}

	/**
	 * Parse and validate JWT with proper iss/aud validation
	 */
	public AgentJwtClaims parseAndValidate(String token) {
		if (jwtSecret == null || jwtSecret.isBlank()) {
			throw new JwtValidationException("JWT signing secret is not configured");
		}

		try {
			Claims claims = Jwts.parser()
					.verifyWith(getSigningKey())
					.requireIssuer(issuer)
					.requireAudience(audience)
					.build()
					.parseSignedClaims(token)
					.getPayload();

			return extractAgentClaims(claims);

		} catch (io.jsonwebtoken.ExpiredJwtException e) {
			log.warn("JWT expired: {}", e.getMessage());
			throw new JwtValidationException("JWT has expired", e);
		} catch (io.jsonwebtoken.security.SignatureException e) {
			log.warn("JWT signature validation failed: {}", e.getMessage());
			throw new JwtValidationException("JWT signature invalid", e);
		} catch (io.jsonwebtoken.MalformedJwtException e) {
			log.warn("Malformed JWT: {}", e.getMessage());
			throw new JwtValidationException("Malformed JWT", e);
		} catch (Exception e) {
			log.warn("JWT validation failed: {}", e.getMessage());
			throw new JwtValidationException("Invalid or expired JWT", e);
		}
	}

	private AgentJwtClaims extractAgentClaims(Claims claims) {
		try {
			UUID agentId = UUID.fromString(claims.get("agent_id", String.class));
			UUID projectId = UUID.fromString(claims.get("project_id", String.class));
			String agentName = claims.get("agent_name", String.class);
			@SuppressWarnings("unchecked")
			List<String> roles = claims.get("roles", List.class);

			return new AgentJwtClaims(
					agentId,
					projectId,
					agentName,
					roles != null ? roles : List.of(),
					claims.getIssuedAt().toInstant(),
					claims.getExpiration().toInstant()
			);
		} catch (Exception e) {
			throw new JwtValidationException("Invalid JWT claims structure", e);
		}
	}

	private SecretKey getSigningKey() {
		byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
		return Keys.hmacShaKeyFor(keyBytes);
	}
}

