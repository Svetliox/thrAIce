package com.thrAIce.mvp.tools.api.dto;

import com.thrAIce.mvp.tools.domain.ToolAuthType;
import com.thrAIce.mvp.tools.domain.ToolType;
import jakarta.validation.constraints.*;

import java.util.Map;

public record ToolCreateRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 10_000) String description,
		@NotNull ToolType type,
		@Size(max = 512) String baseUrl,
		@Size(max = 512) String invokePathTemplate,
		@Pattern(regexp = "(?i)GET|POST|PUT|PATCH|DELETE", message = "httpMethod must be one of GET,POST,PUT,PATCH,DELETE") String httpMethod,
		@Min(value = 100, message = "timeoutMs must be >= 100") @Max(value = 30000, message = "timeoutMs must be <= 30000") Integer timeoutMs,
		@Size(max = 20_000, message = "inputSchemaJson must be at most 20000 characters") String inputSchemaJson,

		// Authentication config
		ToolAuthType authType,
		Map<String, String> authConfig  // Will be encrypted before storage
) {
}
