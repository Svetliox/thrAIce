package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.policies.domain.PolicyDecision;
import com.thrAIce.mvp.policies.domain.PolicyDecisionReason;

import java.util.UUID;

public record PolicyEvaluationResult(
		PolicyDecision decision,
		PolicyDecisionReason reason,
		String explanation,
		String matchedPolicySource,
		UUID matchedPolicyId
) {
	public PolicyEvaluationResult(PolicyDecision decision, PolicyDecisionReason reason) {
		this(decision, reason, defaultExplanation(reason), null, null);
	}

	private static String defaultExplanation(PolicyDecisionReason reason) {
		return switch (reason) {
			case EXPLICIT_DENY -> "A matching policy explicitly denied the request.";
			case EXPLICIT_ALLOW -> "A matching policy explicitly allowed the request.";
			case CONDITION_NOT_MET -> "A policy exists, but its condition expression did not match the request context.";
			case NO_POLICY -> "No policy matched the request context.";
			case ROLE_DISABLED -> "Assigned roles were not active during policy evaluation.";
			case EVALUATION_ERROR -> "Policy evaluation failed closed.";
		};
	}
}

