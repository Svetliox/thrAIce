package com.thrAIce.mvp.policies.api.dto;

import com.thrAIce.mvp.policies.application.PolicyEvaluationContext;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PolicyEvaluationRequest(
		@NotNull UUID agentId,
		@NotNull UUID toolId,
		UUID projectId
) {
	public PolicyEvaluationContext toContext() {
		return new PolicyEvaluationContext(agentId, toolId, projectId);
	}
}

