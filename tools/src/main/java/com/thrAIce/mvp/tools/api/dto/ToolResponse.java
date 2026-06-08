package com.thrAIce.mvp.tools.api.dto;

import com.thrAIce.mvp.tools.domain.ToolAuthType;
import com.thrAIce.mvp.tools.domain.ToolStatus;
import com.thrAIce.mvp.tools.domain.ToolType;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ToolResponse(
		UUID id,
		UUID projectId,
		String name,
		String description,
		ToolType type,
		String baseUrl,
		String invokePathTemplate,
		String httpMethod,
		Integer timeoutMs,
		String inputSchemaJson,

		// Auth type exposed, but NOT the config (security)
		ToolAuthType authType,
		boolean hasAuthConfig, // Indicator that config exists

		ToolStatus status,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt
) {
}
