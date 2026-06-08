package com.thrAIce.mvp.policies.api.dto;

import com.thrAIce.mvp.policies.domain.PolicyEffect;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PolicyUpsertRequest(
		@NotNull PolicyEffect effect,
		@Size(max = 512, message = "conditionExpression must be at most 512 characters")
		String conditionExpression
) {
}

