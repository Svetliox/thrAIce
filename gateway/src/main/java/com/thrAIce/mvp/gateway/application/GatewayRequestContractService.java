package com.thrAIce.mvp.gateway.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.thrAIce.mvp.common.domain.BadRequestException;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteRequest;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteResponse;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.util.*;

@Service
public class GatewayRequestContractService {

	static final int MAX_DEPTH = 8;
	static final int MAX_OBJECT_PROPERTIES = 128;
	static final int MAX_ARRAY_ITEMS = 256;
	static final int MAX_STRING_LENGTH = 8_192;
	static final int MAX_TOTAL_NODES = 2_048;
	static final int MAX_KEY_LENGTH = 128;

	private final ObjectMapper canonicalMapper = JsonMapper.builder()
			.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
			.build();

	public GatewayExecuteRequest validateAndNormalize(GatewayExecuteRequest request) {
		NodeBudget budget = new NodeBudget();
		String normalizedToolName = request.toolName() != null ? request.toolName().trim() : null;
		Map<String, Object> normalizedInput = normalizeMap(request.input(), "input", 0, budget);
		GatewayExecuteRequest.GatewayExecutionOptions opts = request.options();
		GatewayExecuteRequest.GatewayExecutionOptions normalizedOptions = opts == null
				? null
				: new GatewayExecuteRequest.GatewayExecutionOptions(opts.timeoutMs(), opts.allowBinaryResponseBase64());
		return new GatewayExecuteRequest(request.toolId(), normalizedToolName, normalizedInput, normalizedOptions);
	}

	public String hashRequest(GatewayExecuteRequest request) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("toolId", request.toolId() != null ? request.toolId().toString() : null);
		payload.put("toolName", request.toolName());
		payload.put("input", request.input() != null ? request.input() : Map.of());
		payload.put("options", request.options() == null ? null : Map.of(
				"timeoutMs", request.options().timeoutMs(),
				"allowBinaryResponseBase64", request.options().allowBinaryResponseBase64()
		));
		return sha256Hex(writeCanonical(payload));
	}

	public String hashToolResponse(GatewayExecuteResponse.ToolResponse response) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("status", response.status());
		payload.put("headers", response.headers() == null ? Map.of() : new TreeMap<>(response.headers()));
		payload.put("body", response.body());
		payload.put("bodyBase64", response.bodyBase64());
		return sha256Hex(writeCanonical(payload));
	}

	private Map<String, Object> normalizeMap(Map<String, Object> map, String path, int depth, NodeBudget budget) {
		budget.visit(path);
		if (depth > MAX_DEPTH) {
			throw new BadRequestException("Request input exceeds max depth of " + MAX_DEPTH);
		}
		if (map == null || map.isEmpty()) {
			return Map.of();
		}
		if (map.size() > MAX_OBJECT_PROPERTIES) {
			throw new BadRequestException(path + " exceeds max object property count of " + MAX_OBJECT_PROPERTIES);
		}
		TreeMap<String, Object> ordered = new TreeMap<>();
		for (Map.Entry<String, Object> entry : map.entrySet()) {
			String key = entry.getKey();
			if (key == null || key.isBlank()) {
				throw new BadRequestException(path + " contains a blank property name");
			}
			if (key.length() > MAX_KEY_LENGTH) {
				throw new BadRequestException(path + "." + key + " exceeds max key length of " + MAX_KEY_LENGTH);
			}
			ordered.put(key, normalizeValue(entry.getValue(), path + "." + key, depth + 1, budget));
		}
		return Map.copyOf(ordered);
	}

	private Object normalizeValue(Object value, String path, int depth, NodeBudget budget) {
		budget.visit(path);
		if (depth > MAX_DEPTH) {
			throw new BadRequestException("Request input exceeds max depth of " + MAX_DEPTH);
		}
		if (value == null || value instanceof Number || value instanceof Boolean) {
			return value;
		}
		if (value instanceof String s) {
			if (s.length() > MAX_STRING_LENGTH) {
				throw new BadRequestException(path + " exceeds max string length of " + MAX_STRING_LENGTH);
			}
			return s;
		}
		if (value instanceof Map<?, ?> nested) {
			if (nested.size() > MAX_OBJECT_PROPERTIES) {
				throw new BadRequestException(path + " exceeds max object property count of " + MAX_OBJECT_PROPERTIES);
			}
			TreeMap<String, Object> ordered = new TreeMap<>();
			for (Map.Entry<?, ?> entry : nested.entrySet()) {
				if (!(entry.getKey() instanceof String key)) {
					throw new BadRequestException(path + " contains a non-string property name");
				}
				if (key.isBlank()) {
					throw new BadRequestException(path + " contains a blank property name");
				}
				if (key.length() > MAX_KEY_LENGTH) {
					throw new BadRequestException(path + "." + key + " exceeds max key length of " + MAX_KEY_LENGTH);
				}
				ordered.put(key, normalizeValue(entry.getValue(), path + "." + key, depth + 1, budget));
			}
			return Map.copyOf(ordered);
		}
		if (value instanceof List<?> list) {
			if (list.size() > MAX_ARRAY_ITEMS) {
				throw new BadRequestException(path + " exceeds max array size of " + MAX_ARRAY_ITEMS);
			}
			List<Object> normalized = new ArrayList<>(list.size());
			for (int i = 0; i < list.size(); i++) {
				normalized.add(normalizeValue(list.get(i), path + "[" + i + "]", depth + 1, budget));
			}
			return List.copyOf(normalized);
		}
		throw new BadRequestException(path + " contains unsupported value type: " + value.getClass().getSimpleName());
	}

	private byte[] writeCanonical(Object payload) {
		try {
			return canonicalMapper.writeValueAsBytes(payload);
		} catch (Exception e) {
			throw new BadRequestException("Failed to canonicalize request payload");
		}
	}

	private String sha256Hex(byte[] payload) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(payload);
			StringBuilder sb = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		} catch (Exception e) {
			throw new IllegalStateException("SHA-256 unavailable", e);
		}
	}

	private static final class NodeBudget {
		private int visited;

		void visit(String path) {
			visited++;
			if (visited > MAX_TOTAL_NODES) {
				throw new BadRequestException(path + " exceeds max total node count of " + MAX_TOTAL_NODES);
			}
		}
	}
}


