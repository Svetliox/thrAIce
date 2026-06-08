package com.thrAIce.mvp.policies.api.dto;

import com.thrAIce.mvp.policies.domain.RoleStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record RoleResponse(
		UUID id,
		UUID projectId,
		String name,
		String description,
		RoleStatus status,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt
) {
}

