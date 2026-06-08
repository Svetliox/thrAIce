package com.thrAIce.mvp.policies.api;

import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.policies.api.dto.PolicyEvaluationRequest;
import com.thrAIce.mvp.policies.api.dto.PolicyEvaluationResponse;
import com.thrAIce.mvp.policies.application.PolicyEvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/v1/policies/evaluate", "/api/v1/projects/{projectId}/policies/evaluate"})
@RequiredArgsConstructor
@Tag(name = "Policy Evaluation", description = "Runtime RBAC evaluation (used by Gateway in Phase 3)")
public class PolicyEvaluationController {
	private final PolicyEvaluationService policyEvaluationService;

	@Operation(summary = "Evaluate if an agent can execute a tool")
	@PostMapping
	public PolicyEvaluationResponse evaluate(@Valid @RequestBody PolicyEvaluationRequest request, HttpServletRequest servletRequest) {
		var context = request.toContext();
		var resolvedProjectId = ProjectContext.requireProjectId(servletRequest, true);
		var result = policyEvaluationService.evaluate(
				new com.thrAIce.mvp.policies.application.PolicyEvaluationContext(
						context.agentId(),
						context.toolId(),
						resolvedProjectId
				)
		);
		return new PolicyEvaluationResponse(
				result.decision(),
				result.reason(),
				result.explanation(),
				result.matchedPolicySource(),
				result.matchedPolicyId()
		);
	}

	@Operation(summary = "Explain policy decision", description = "Evaluates policy with the provided context and returns explanation metadata about the matched rule.")
	@PostMapping("/explain")
	public PolicyEvaluationResponse explain(@Valid @RequestBody PolicyEvaluationRequest request, HttpServletRequest servletRequest) {
		return evaluate(request, servletRequest);
	}
}

