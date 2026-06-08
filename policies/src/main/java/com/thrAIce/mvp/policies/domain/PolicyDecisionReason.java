package com.thrAIce.mvp.policies.domain;

public enum PolicyDecisionReason {
	EXPLICIT_DENY,
	EXPLICIT_ALLOW,
	CONDITION_NOT_MET,
	NO_POLICY,
	ROLE_DISABLED,
	EVALUATION_ERROR
}
