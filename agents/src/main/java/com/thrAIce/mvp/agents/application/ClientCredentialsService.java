package com.thrAIce.mvp.agents.application;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class ClientCredentialsService {
	private static final int SALT_BYTES = 16;
	private static final int ITERATIONS = 120_000;
	private static final int KEY_LENGTH_BYTES = 32;
	private static final int SECRET_LENGTH = 32;
	private static final SecureRandom RANDOM = new SecureRandom();

	public String generateClientSecret() {
		byte[] randomBytes = new byte[SECRET_LENGTH];
		RANDOM.nextBytes(randomBytes);
		return "cs_" + Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	}

	public String hashSecret(String plainSecret) {
		byte[] salt = new byte[SALT_BYTES];
		RANDOM.nextBytes(salt);
		byte[] hash = pbkdf2(plainSecret.getBytes(StandardCharsets.UTF_8), salt, ITERATIONS, KEY_LENGTH_BYTES);
		return "pbkdf2$" + ITERATIONS + "$" + b64(salt) + "$" + b64(hash);
	}

	public boolean verifySecret(String plainSecret, String storedHash) {
		if (plainSecret == null || storedHash == null || storedHash.isBlank()) {
			return false;
		}
		String[] parts = storedHash.split("\\$");
		if (parts.length != 4 || !"pbkdf2".equals(parts[0])) {
			return false;
		}
		int iterations;
		try {
			iterations = Integer.parseInt(parts[1]);
		} catch (NumberFormatException ex) {
			return false;
		}
		byte[] salt;
		byte[] expected;
		try {
			salt = Base64.getUrlDecoder().decode(parts[2]);
			expected = Base64.getUrlDecoder().decode(parts[3]);
		} catch (IllegalArgumentException ex) {
			return false;
		}
		byte[] actual = pbkdf2(plainSecret.getBytes(StandardCharsets.UTF_8), salt, iterations, expected.length);
		return MessageDigest.isEqual(actual, expected);
	}

	public String generateClientId(String agentName) {
		String normalized = agentName == null ? "agent" : agentName.trim().toLowerCase()
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("^-+|-+$", "")
				.replaceAll("-+", "-");
		if (normalized.isBlank()) {
			normalized = "agent";
		}
		byte[] randomBytes = new byte[4];
		RANDOM.nextBytes(randomBytes);
		String suffix = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes)
				.replaceAll("[^a-zA-Z0-9]", "")
				.toLowerCase();
		if (suffix.length() > 6) {
			suffix = suffix.substring(0, 6);
		}
		return normalized + "-" + suffix;
	}

	private byte[] pbkdf2(byte[] input, byte[] salt, int iterations, int keyLengthBytes) {
		try {
			javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
			javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
					new String(input, StandardCharsets.UTF_8).toCharArray(),
					salt,
					iterations,
					keyLengthBytes * 8
			);
			return factory.generateSecret(spec).getEncoded();
		} catch (Exception ex) {
			throw new IllegalStateException("Failed to hash client secret", ex);
		}
	}

	private String b64(byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}

