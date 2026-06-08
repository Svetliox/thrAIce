package com.thrAIce.mvp.policies.api.dto;

import com.thrAIce.mvp.policies.domain.PolicyEffect;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PolicyResponse(
		UUID id,
		UUID projectId,
		UUID subjectId,
		UUID toolId,
		PolicyEffect effect,
		String conditionExpression,
		OffsetDateTime createdAt
) {
}

