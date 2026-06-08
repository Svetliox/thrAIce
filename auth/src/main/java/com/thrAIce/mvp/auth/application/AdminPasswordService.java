package com.thrAIce.mvp.auth.application;

import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class AdminPasswordService {
	private static final int SALT_BYTES = 16;
	private static final int ITERATIONS = 120_000;
	private static final int KEY_LENGTH_BITS = 256;
	private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

	private final SecureRandom secureRandom = new SecureRandom();

	public String hash(String password) {
		byte[] salt = new byte[SALT_BYTES];
		secureRandom.nextBytes(salt);
		byte[] hashed = pbkdf2(password.toCharArray(), salt, ITERATIONS);
		return "pbkdf2$" + ITERATIONS + "$" + b64(salt) + "$" + b64(hashed);
	}

	public boolean matches(String rawPassword, String storedHash) {
		if (rawPassword == null || storedHash == null || storedHash.isBlank()) {
			return false;
		}
		String candidate = hashWithStoredSalt(rawPassword, storedHash);
		if (candidate.isBlank()) {
			return false;
		}
		return MessageDigest.isEqual(candidate.getBytes(StandardCharsets.UTF_8), storedHash.getBytes(StandardCharsets.UTF_8));
	}

	private String hashWithStoredSalt(String rawPassword, String stored) {
		String[] parts = stored.split("\\$");
		if (parts.length != 4 || !"pbkdf2".equals(parts[0])) {
			return "";
		}
		int iterations;
		try {
			iterations = Integer.parseInt(parts[1]);
		} catch (NumberFormatException ex) {
			return "";
		}
		byte[] salt;
		try {
			salt = Base64.getUrlDecoder().decode(parts[2]);
		} catch (IllegalArgumentException ex) {
			return "";
		}
		byte[] hashed = pbkdf2(rawPassword.toCharArray(), salt, iterations);
		return "pbkdf2$" + iterations + "$" + parts[2] + "$" + b64(hashed);
	}

	private byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
		try {
			PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS);
			SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
			return skf.generateSecret(spec).getEncoded();
		} catch (Exception ex) {
			throw new IllegalStateException("Failed to hash admin password", ex);
		}
	}

	private String b64(byte[] bytes) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}

