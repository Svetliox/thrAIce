package com.thrAIce.mvp.policies.application;

import java.util.UUID;

public record PolicyEvaluationContext(
		UUID agentId,
		UUID toolId,
		UUID projectId
) {
}

