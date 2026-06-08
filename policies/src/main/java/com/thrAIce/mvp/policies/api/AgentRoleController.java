package com.thrAIce.mvp.policies.api;

import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.policies.api.dto.AgentRoleAssignRequest;
import com.thrAIce.mvp.policies.application.AgentRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/agents/{agentId}/roles", "/api/v1/projects/{projectId}/agents/{agentId}/roles"})
@RequiredArgsConstructor
@Tag(name = "Agent Roles", description = "Role assignments for agents")
public class AgentRoleController {
	private final AgentRoleService agentRoleService;

	@Operation(summary = "Assign role to agent")
	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void assign(@PathVariable UUID agentId, @Valid @RequestBody AgentRoleAssignRequest request, HttpServletRequest servletRequest) {
		agentRoleService.assign(ProjectContext.requireProjectId(servletRequest, true), agentId, request.roleId());
	}

	@Operation(summary = "Remove role from agent")
	@DeleteMapping("/{roleId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void unassign(@PathVariable UUID agentId, @PathVariable UUID roleId, HttpServletRequest servletRequest) {
		agentRoleService.unassign(ProjectContext.requireProjectId(servletRequest, true), agentId, roleId);
	}
}

