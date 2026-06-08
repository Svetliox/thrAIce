package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.policies.domain.PolicyDecision;
import com.thrAIce.mvp.policies.domain.PolicyDecisionReason;
import com.thrAIce.mvp.policies.domain.PolicyEffect;
import com.thrAIce.mvp.policies.domain.RoleStatus;
import com.thrAIce.mvp.policies.infrastructure.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PolicyEvaluationService {
	// Note: In Phase 2 (MVP RBAC core), evaluation is based solely on policy/role assignments.
	// Agent/Tool lifecycle status enforcement is handled at the gateway (Phase 3) and by upstream modules.
	private final RoleRepository roleRepository;
	private final AgentRoleRepository agentRoleRepository;
	private final AgentToolPolicyRepository agentToolPolicyRepository;
	private final RoleToolPolicyRepository roleToolPolicyRepository;
	private final PolicyConditionEvaluator policyConditionEvaluator;

	/**
	 * Evaluate policy using JWT role names (no DB lookup for roles).
	 * This is the preferred method for gateway execution.
	 */
	@Transactional(readOnly = true)
	public PolicyEvaluationResult evaluateFromJwtClaims(
			UUID projectId,
			UUID agentId,
			UUID toolId,
			List<String> rolesFromJwt
	) {
		try {
			PolicyEvaluationResult directAllow = null;
			boolean sawConditionMiss = false;
			String firstConditionMissExplanation = null;

			// 1) Direct agent -> tool policy
			var context = new PolicyEvaluationContext(agentId, toolId, projectId);
			var direct = agentToolPolicyRepository.findByProjectIdAndAgentIdAndToolId(projectId, agentId, toolId).orElse(null);
			if (direct != null) {
				var condition = policyConditionEvaluator.evaluate(direct.getConditionExpression(), context);
				if (condition.matched()) {
					if (direct.getEffect() == PolicyEffect.DENY) {
						return new PolicyEvaluationResult(
								PolicyDecision.DENY,
								PolicyDecisionReason.EXPLICIT_DENY,
								"Direct agent-tool policy denied the request. " + condition.explanation(),
								"DIRECT_AGENT_TOOL",
								direct.getId()
						);
					}
					directAllow = new PolicyEvaluationResult(
							PolicyDecision.ALLOW,
							PolicyDecisionReason.EXPLICIT_ALLOW,
							"Direct agent-tool policy allowed the request. " + condition.explanation(),
							"DIRECT_AGENT_TOOL",
							direct.getId()
					);
				} else {
					sawConditionMiss = true;
					firstConditionMissExplanation = "Direct agent-tool policy condition did not match: " + condition.explanation();
				}
			}

			// 2) Role-based policies (using roles from JWT claims - no DB lookup!)
			PolicyEvaluationResult roleAllow = null;
			if (!rolesFromJwt.isEmpty()) {
				var rolePolicies = roleToolPolicyRepository.findByProjectIdAndRoleNamesAndToolId(projectId, rolesFromJwt, toolId);
				for (RoleToolPolicyEntity rolePolicy : rolePolicies) {
					var condition = policyConditionEvaluator.evaluate(rolePolicy.getConditionExpression(), context);
					if (!condition.matched()) {
						sawConditionMiss = true;
						if (firstConditionMissExplanation == null) {
							firstConditionMissExplanation = "Role-tool policy condition did not match: " + condition.explanation();
						}
						continue;
					}
					if (rolePolicy.getEffect() == PolicyEffect.DENY) {
						return new PolicyEvaluationResult(
								PolicyDecision.DENY,
								PolicyDecisionReason.EXPLICIT_DENY,
								"Role-tool policy denied the request. " + condition.explanation(),
								"ROLE_TOOL",
								rolePolicy.getId()
						);
					}
					if (roleAllow == null) {
						roleAllow = new PolicyEvaluationResult(
								PolicyDecision.ALLOW,
								PolicyDecisionReason.EXPLICIT_ALLOW,
								"Role-tool policy allowed the request. " + condition.explanation(),
								"ROLE_TOOL",
								rolePolicy.getId()
						);
					}
				}
			}

			if (directAllow != null) {
				return directAllow;
			}
			if (roleAllow != null) {
				return roleAllow;
			}
			if (sawConditionMiss) {
				return new PolicyEvaluationResult(
						PolicyDecision.DENY,
						PolicyDecisionReason.CONDITION_NOT_MET,
						firstConditionMissExplanation != null ? firstConditionMissExplanation : "A policy exists, but its condition expression did not match the request context.",
						null,
						null
				);
			}
			return new PolicyEvaluationResult(PolicyDecision.DENY, PolicyDecisionReason.NO_POLICY);
		} catch (Exception e) {
			return new PolicyEvaluationResult(
					PolicyDecision.DENY,
					PolicyDecisionReason.EVALUATION_ERROR,
					"Policy evaluation failed closed: " + e.getMessage(),
					null,
					null
			);
		}
	}

	@Transactional(readOnly = true)
	public PolicyEvaluationResult evaluate(UUID projectId, UUID agentId, UUID toolId) {
		return evaluate(new PolicyEvaluationContext(agentId, toolId, projectId));
	}

	@Transactional(readOnly = true)
	public PolicyEvaluationResult evaluate(PolicyEvaluationContext context) {
		try {
			PolicyEvaluationResult directAllow = null;
			boolean sawConditionMiss = false;
			String firstConditionMissExplanation = null;

			// 1) Direct agent -> tool policy
			var direct = agentToolPolicyRepository.findByProjectIdAndAgentIdAndToolId(context.projectId(), context.agentId(), context.toolId()).orElse(null);
			if (direct != null) {
				var condition = policyConditionEvaluator.evaluate(direct.getConditionExpression(), context);
				if (condition.matched()) {
					if (direct.getEffect() == PolicyEffect.DENY) {
						return new PolicyEvaluationResult(
								PolicyDecision.DENY,
								PolicyDecisionReason.EXPLICIT_DENY,
								"Direct agent-tool policy denied the request. " + condition.explanation(),
								"DIRECT_AGENT_TOOL",
								direct.getId()
						);
					}
					directAllow = new PolicyEvaluationResult(
							PolicyDecision.ALLOW,
							PolicyDecisionReason.EXPLICIT_ALLOW,
							"Direct agent-tool policy allowed the request. " + condition.explanation(),
							"DIRECT_AGENT_TOOL",
							direct.getId()
					);
				} else {
					sawConditionMiss = true;
					firstConditionMissExplanation = "Direct agent-tool policy condition did not match: " + condition.explanation();
				}
			}

			// 2) Role-derived policies (only ACTIVE roles count)
			List<UUID> roleIds = agentRoleRepository.findAllByProjectIdAndIdAgentId(context.projectId(), context.agentId()).stream()
					.map(ar -> ar.getId().getRoleId())
					.sorted()
					.toList();
			PolicyEvaluationResult roleAllow = null;
			if (!roleIds.isEmpty()) {
				List<UUID> activeRoleIds = roleRepository.findIdsByProjectIdAndIdInAndStatus(context.projectId(), roleIds, RoleStatus.ACTIVE);
				if (!activeRoleIds.isEmpty()) {
					var rolePolicies = roleToolPolicyRepository.findAllByProjectIdAndRoleIdInAndToolId(context.projectId(), activeRoleIds, context.toolId()).stream()
							.sorted(Comparator.comparing(RoleToolPolicyEntity::getRoleId)
									.thenComparing(RoleToolPolicyEntity::getId, Comparator.nullsLast(UUID::compareTo)))
							.toList();
					for (RoleToolPolicyEntity rolePolicy : rolePolicies) {
						var condition = policyConditionEvaluator.evaluate(rolePolicy.getConditionExpression(), context);
						if (!condition.matched()) {
							sawConditionMiss = true;
							if (firstConditionMissExplanation == null) {
								firstConditionMissExplanation = "Role-tool policy condition did not match: " + condition.explanation();
							}
							continue;
						}
						if (rolePolicy.getEffect() == PolicyEffect.DENY) {
							return new PolicyEvaluationResult(
									PolicyDecision.DENY,
									PolicyDecisionReason.EXPLICIT_DENY,
									"Role-tool policy denied the request. " + condition.explanation(),
									"ROLE_TOOL",
									rolePolicy.getId()
							);
						}
						if (roleAllow == null) {
							roleAllow = new PolicyEvaluationResult(
									PolicyDecision.ALLOW,
									PolicyDecisionReason.EXPLICIT_ALLOW,
									"Role-tool policy allowed the request. " + condition.explanation(),
									"ROLE_TOOL",
									rolePolicy.getId()
							);
						}
					}
				}
			}

			if (directAllow != null) {
				return directAllow;
			}
			if (roleAllow != null) {
				return roleAllow;
			}
			if (sawConditionMiss) {
				return new PolicyEvaluationResult(
						PolicyDecision.DENY,
						PolicyDecisionReason.CONDITION_NOT_MET,
						firstConditionMissExplanation != null ? firstConditionMissExplanation : "A policy exists, but its condition expression did not match the request context.",
						null,
						null
				);
			}
			return new PolicyEvaluationResult(PolicyDecision.DENY, PolicyDecisionReason.NO_POLICY);
		} catch (Exception e) {
			return new PolicyEvaluationResult(
					PolicyDecision.DENY,
					PolicyDecisionReason.EVALUATION_ERROR,
					"Policy evaluation failed closed: " + e.getMessage(),
					null,
					null
			);
		}
	}

}
