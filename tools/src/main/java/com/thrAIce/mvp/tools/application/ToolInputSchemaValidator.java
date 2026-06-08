package com.thrAIce.mvp.tools.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrAIce.mvp.common.domain.BadRequestException;

import java.util.*;

public final class ToolInputSchemaValidator {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final Set<String> SUPPORTED_TYPES = Set.of("string", "number", "integer", "boolean", "object", "array", "null");

	private ToolInputSchemaValidator() {
	}

	public static String normalizeAndValidateSchema(String schemaJson) {
		if (schemaJson == null || schemaJson.isBlank()) {
			return null;
		}
		JsonNode root = parseJson(schemaJson, "Invalid inputSchemaJson: malformed JSON");
		if (!root.isObject()) {
			throw new BadRequestException("Invalid inputSchemaJson: schema root must be an object");
		}
		String type = textValue(root.get("type"));
		if (!"object".equals(type)) {
			throw new BadRequestException("Invalid inputSchemaJson: root type must be \"object\"");
		}
		JsonNode properties = root.get("properties");
		if (properties != null && !properties.isObject()) {
			throw new BadRequestException("Invalid inputSchemaJson: properties must be an object");
		}
		Set<String> allowedFields = new HashSet<>();
		if (properties != null) {
			Iterator<Map.Entry<String, JsonNode>> fields = properties.fields();
			while (fields.hasNext()) {
				Map.Entry<String, JsonNode> entry = fields.next();
				String fieldName = entry.getKey();
				allowedFields.add(fieldName);
				JsonNode def = entry.getValue();
				if (!def.isObject()) {
					throw new BadRequestException("Invalid inputSchemaJson: property definition for \"" + fieldName + "\" must be an object");
				}
				String propertyType = textValue(def.get("type"));
				if (propertyType == null || !SUPPORTED_TYPES.contains(propertyType)) {
					throw new BadRequestException("Invalid inputSchemaJson: property \"" + fieldName + "\" has unsupported type");
				}
			}
		}
		JsonNode required = root.get("required");
		if (required != null) {
			if (!required.isArray()) {
				throw new BadRequestException("Invalid inputSchemaJson: required must be an array");
			}
			for (JsonNode n : required) {
				if (!n.isTextual()) {
					throw new BadRequestException("Invalid inputSchemaJson: required entries must be strings");
				}
				String requiredField = n.asText();
				if (!allowedFields.contains(requiredField)) {
					throw new BadRequestException("Invalid inputSchemaJson: required field \"" + requiredField + "\" is not defined in properties");
				}
			}
		}
		JsonNode additionalProps = root.get("additionalProperties");
		if (additionalProps != null && !additionalProps.isBoolean()) {
			throw new BadRequestException("Invalid inputSchemaJson: additionalProperties must be boolean when provided");
		}
		try {
			return MAPPER.writeValueAsString(root);
		} catch (Exception e) {
			throw new BadRequestException("Invalid inputSchemaJson: unable to normalize schema JSON");
		}
	}

	public static void validateInput(Map<String, Object> input, String schemaJson) {
		if (schemaJson == null || schemaJson.isBlank()) {
			return;
		}
		JsonNode root = parseJson(schemaJson, "Tool input schema is invalid JSON");
		if (!root.isObject() || !"object".equals(textValue(root.get("type")))) {
			throw new BadRequestException("Tool input schema is invalid: root type must be object");
		}
		Map<String, String> propertyTypes = extractPropertyTypes(root.get("properties"));
		Set<String> requiredFields = extractRequired(root.get("required"));
		boolean allowAdditional = root.path("additionalProperties").isMissingNode() || root.path("additionalProperties").asBoolean(true);

		Map<String, Object> actualInput = input == null ? Map.of() : input;
		for (String requiredField : requiredFields) {
			if (!actualInput.containsKey(requiredField)) {
				throw new BadRequestException("Input validation failed: missing required field \"" + requiredField + "\"");
			}
		}
		for (Map.Entry<String, Object> entry : actualInput.entrySet()) {
			String field = entry.getKey();
			if (!propertyTypes.containsKey(field)) {
				if (!allowAdditional) {
					throw new BadRequestException("Input validation failed: unknown field \"" + field + "\"");
				}
				continue;
			}
			String expectedType = propertyTypes.get(field);
			if (!matchesType(entry.getValue(), expectedType)) {
				throw new BadRequestException("Input validation failed: field \"" + field + "\" must be of type \"" + expectedType + "\"");
			}
		}
	}

	private static JsonNode parseJson(String json, String message) {
		try {
			return MAPPER.readTree(json);
		} catch (Exception e) {
			throw new BadRequestException(message);
		}
	}

	private static String textValue(JsonNode node) {
		return (node != null && node.isTextual()) ? node.asText() : null;
	}

	private static Map<String, String> extractPropertyTypes(JsonNode properties) {
		Map<String, String> types = new HashMap<>();
		if (properties == null || properties.isMissingNode()) {
			return types;
		}
		if (!properties.isObject()) {
			throw new BadRequestException("Tool input schema is invalid: properties must be object");
		}
		Iterator<Map.Entry<String, JsonNode>> fields = properties.fields();
		while (fields.hasNext()) {
			Map.Entry<String, JsonNode> e = fields.next();
			String field = e.getKey();
			JsonNode def = e.getValue();
			if (!def.isObject()) {
				throw new BadRequestException("Tool input schema is invalid: property definition for \"" + field + "\" must be object");
			}
			String type = textValue(def.get("type"));
			if (type == null || !SUPPORTED_TYPES.contains(type)) {
				throw new BadRequestException("Tool input schema is invalid: property \"" + field + "\" has unsupported type");
			}
			types.put(field, type);
		}
		return types;
	}

	private static Set<String> extractRequired(JsonNode required) {
		Set<String> out = new HashSet<>();
		if (required == null || required.isMissingNode()) {
			return out;
		}
		if (!required.isArray()) {
			throw new BadRequestException("Tool input schema is invalid: required must be array");
		}
		for (JsonNode n : required) {
			if (!n.isTextual()) {
				throw new BadRequestException("Tool input schema is invalid: required entries must be strings");
			}
			out.add(n.asText());
		}
		return out;
	}

	private static boolean matchesType(Object value, String expectedType) {
		return switch (expectedType) {
			case "string" -> value instanceof String;
			case "number" -> value instanceof Number;
			case "integer" -> value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long;
			case "boolean" -> value instanceof Boolean;
			case "object" -> value instanceof Map<?, ?>;
			case "array" -> value instanceof java.util.List<?>;
			case "null" -> value == null;
			default -> false;
		};
	}
}

