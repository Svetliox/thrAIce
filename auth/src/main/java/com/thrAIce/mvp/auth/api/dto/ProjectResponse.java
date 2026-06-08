package com.thrAIce.mvp.auth.api.dto;

import com.thrAIce.mvp.auth.domain.ProjectStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProjectResponse(
		UUID projectId,
		String name,
		String description,
		ProjectStatus status,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt
) {
}

