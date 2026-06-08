package com.thrAIce.mvp.audit.application;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * MVP write-time masking.
 *
 * Rules:
 * - mask a small set of known-sensitive keys (case-insensitive match)
 * - do not attempt deep/object graph masking in MVP (keep deterministic and cheap)
 */
public class AuditMetadataMasker {
	private static final Set<String> SENSITIVE_KEYS = Set.of(
			"authorization",
			"cookie",
			"set-cookie",
			"x-api-key",
			"apiKey",
			"apikey",
			"secret",
			"password",
			"token",
			"access_token",
			"refresh_token"
	);

	public Map<String, Object> mask(Map<String, Object> metadata) {
		Map<String, Object> src = metadata != null ? metadata : Map.of();
		if (src.isEmpty()) {
			return Map.of();
		}
		Map<String, Object> out = new HashMap<>(src.size());
		for (var e : src.entrySet()) {
			String key = e.getKey();
			Object value = e.getValue();
			if (key != null && SENSITIVE_KEYS.contains(key.toLowerCase())) {
				out.put(key, "***");
			} else {
				out.put(key, value);
			}
		}
		return out;
	}
}

