package com.thrAIce.mvp.policies.api.dto;

import com.thrAIce.mvp.policies.domain.PolicyDecision;
import com.thrAIce.mvp.policies.domain.PolicyDecisionReason;

import java.util.UUID;

public record PolicyEvaluationResponse(
		PolicyDecision decision,
		PolicyDecisionReason reason,
		String explanation,
		String matchedPolicySource,
		UUID matchedPolicyId
) {
}

