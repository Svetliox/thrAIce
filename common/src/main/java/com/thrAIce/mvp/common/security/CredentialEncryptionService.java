package com.thrAIce.mvp.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

/**
 * AES-256-GCM encryption for sensitive credential storage
 */
@Service
@RequiredArgsConstructor
public class CredentialEncryptionService {

	@Value("${thrAIce.encryption.key:CHANGE_ME_IN_PRODUCTION_32_BYTES}")
	private String encryptionKeyBase64;

	private static final String ALGORITHM = "AES/GCM/NoPadding";
	private static final int GCM_TAG_LENGTH = 128;
	private static final int GCM_IV_LENGTH = 12;
	private static final SecureRandom RANDOM = new SecureRandom();
	private final ObjectMapper objectMapper = new ObjectMapper();

	/**
	 * Encrypt credential config map to Base64 string
	 */
	public String encrypt(Map<String, String> config) {
		if (config == null || config.isEmpty()) {
			return null;
		}

		try {
			// Serialize to JSON
			String json = objectMapper.writeValueAsString(config);
			byte[] plaintext = json.getBytes("UTF-8");

			// Generate random IV
			byte[] iv = new byte[GCM_IV_LENGTH];
			RANDOM.nextBytes(iv);

			// Get encryption key
			SecretKey key = getSecretKey();

			// Encrypt
			Cipher cipher = Cipher.getInstance(ALGORITHM);
			GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
			cipher.init(Cipher.ENCRYPT_MODE, key, spec);
			byte[] ciphertext = cipher.doFinal(plaintext);

			// Combine IV + ciphertext
			byte[] combined = new byte[iv.length + ciphertext.length];
			System.arraycopy(iv, 0, combined, 0, iv.length);
			System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

			// Encode to Base64
			return Base64.getEncoder().encodeToString(combined);

		} catch (Exception e) {
			throw new RuntimeException("Failed to encrypt credentials", e);
		}
	}

	/**
	 * Decrypt Base64 string to credential config map
	 */
	@SuppressWarnings("unchecked")
	public Map<String, String> decrypt(String encryptedBase64) {
		if (encryptedBase64 == null || encryptedBase64.isBlank()) {
			return Map.of();
		}

		try {
			// Decode from Base64
			byte[] combined = Base64.getDecoder().decode(encryptedBase64);

			// Extract IV and ciphertext
			byte[] iv = new byte[GCM_IV_LENGTH];
			byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH];
			System.arraycopy(combined, 0, iv, 0, iv.length);
			System.arraycopy(combined, iv.length, ciphertext, 0, ciphertext.length);

			// Get decryption key
			SecretKey key = getSecretKey();

			// Decrypt
			Cipher cipher = Cipher.getInstance(ALGORITHM);
			GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
			cipher.init(Cipher.DECRYPT_MODE, key, spec);
			byte[] plaintext = cipher.doFinal(ciphertext);

			// Deserialize from JSON
			String json = new String(plaintext, "UTF-8");
			return objectMapper.readValue(json, Map.class);

		} catch (Exception e) {
			throw new RuntimeException("Failed to decrypt credentials", e);
		}
	}

	private SecretKey getSecretKey() {
		// Decode Base64 key or use raw bytes
		byte[] keyBytes;
		try {
			keyBytes = Base64.getDecoder().decode(encryptionKeyBase64);
		} catch (Exception e) {
			// Fallback: use raw string bytes (NOT recommended for production!)
			try {
				keyBytes = encryptionKeyBase64.getBytes("UTF-8");
			} catch (UnsupportedEncodingException ex) {
				throw new RuntimeException("UTF-8 encoding not supported", ex);
			}
		}

		if (keyBytes.length != 32) {
			throw new IllegalStateException(
					"Encryption key must be 32 bytes (256 bits). Current: " + keyBytes.length + " bytes. " +
							"Generate with: openssl rand -base64 32"
			);
		}

		return new SecretKeySpec(keyBytes, "AES");
	}
}

