package com.thrAIce.mvp.policies.api;

import com.thrAIce.mvp.common.api.PageResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.policies.api.dto.PolicyResponse;
import com.thrAIce.mvp.policies.api.dto.PolicyUpsertRequest;
import com.thrAIce.mvp.policies.application.PolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Policies", description = "RBAC policy administration")
@RequestMapping({"/api/v1/policies", "/api/v1/projects/{projectId}/policies"})
public class PolicyAdminController {
	private final PolicyService policyService;

	@Operation(
			summary = "List direct agent->tool policies",
			description = "Returns configured (authoritative) direct agent->tool policies. This is used by the UI to render the current policy state (distinct from Audit-observed decisions)."
	)
	@GetMapping("/agents/tools")
	public PageResponse<PolicyResponse> listAgentToolPolicies(
			HttpServletRequest servletRequest,
			@Parameter(description = "Pagination information", example = "page=0&size=200&sort=createdAt,desc")
			@PageableDefault(size = 200, sort = "createdAt") Pageable pageable,
			@Parameter(description = "Optional agentId filter")
			@RequestParam(required = false) UUID agentId,
			@Parameter(description = "Optional toolId filter")
			@RequestParam(required = false) UUID toolId
	) {
		return policyService.listAgentToolPolicies(ProjectContext.requireProjectId(servletRequest, true), pageable, agentId, toolId);
	}

	@Operation(summary = "Upsert direct agent->tool policy")
	@PutMapping("/agents/{agentId}/tools/{toolId}")
	public PolicyResponse upsertAgentTool(@PathVariable UUID agentId, @PathVariable UUID toolId,
							 @Valid @RequestBody PolicyUpsertRequest request,
							 HttpServletRequest servletRequest) {
		return policyService.upsertAgentToolPolicy(ProjectContext.requireProjectId(servletRequest, true), agentId, toolId, request);
	}

	@Operation(summary = "Delete direct agent->tool policy")
	@DeleteMapping("/agents/{agentId}/tools/{toolId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteAgentTool(@PathVariable UUID agentId, @PathVariable UUID toolId, HttpServletRequest servletRequest) {
		policyService.deleteAgentToolPolicy(ProjectContext.requireProjectId(servletRequest, true), agentId, toolId);
	}

	@Operation(summary = "Upsert role->tool policy")
	@PutMapping("/roles/{roleId}/tools/{toolId}")
	public PolicyResponse upsertRoleTool(@PathVariable UUID roleId, @PathVariable UUID toolId,
						@Valid @RequestBody PolicyUpsertRequest request,
						HttpServletRequest servletRequest) {
		return policyService.upsertRoleToolPolicy(ProjectContext.requireProjectId(servletRequest, true), roleId, toolId, request);
	}

	@Operation(summary = "Delete role->tool policy")
	@DeleteMapping("/roles/{roleId}/tools/{toolId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteRoleTool(@PathVariable UUID roleId, @PathVariable UUID toolId, HttpServletRequest servletRequest) {
		policyService.deleteRoleToolPolicy(ProjectContext.requireProjectId(servletRequest, true), roleId, toolId);
	}

}

