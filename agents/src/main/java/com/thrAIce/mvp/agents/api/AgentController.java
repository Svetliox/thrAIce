package com.thrAIce.mvp.agents.api;

import com.thrAIce.mvp.agents.api.dto.*;
import com.thrAIce.mvp.agents.application.AgentService;
import com.thrAIce.mvp.agents.domain.AgentStatus;
import com.thrAIce.mvp.common.api.PageResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/agents", "/api/v1/projects/{projectId}/agents"})
@RequiredArgsConstructor
@Tag(name = "Agents", description = "Agent lifecycle management")
public class AgentController {

	private final AgentService agentService;

	@Operation(summary = "Create agent")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CreateAgentResponse create(@Valid @RequestBody AgentCreateRequest request, HttpServletRequest servletRequest) {
		return agentService.create(ProjectContext.requireProjectId(servletRequest, true), request);
	}

	@Operation(summary = "List agents", description = "Returns a paginated list of agents. By default only ACTIVE agents are returned; pass status=DISABLED to include soft-deleted agents.")
	@GetMapping
	public PageResponse<AgentResponse> list(
			HttpServletRequest servletRequest,
			@Parameter(description = "Pagination information", example = "page=0&size=20&sort=createdAt,desc")
			@PageableDefault(size = 20, sort = "createdAt") Pageable pageable,
			@Parameter(description = "Optional status filter. If omitted, defaults to ACTIVE.")
			@RequestParam(required = false) AgentStatus status
	) {
		Page<AgentResponse> page = agentService.list(ProjectContext.requireProjectId(servletRequest, true), pageable, status);
		return new PageResponse<>(page.getContent(), page.getTotalElements(), page.getTotalPages(), page.getSize(), page.getNumber());
	}

	@Operation(summary = "Get agent", description = "Fetch a single agent by id.")
	@GetMapping("/{agentId}")
	public AgentResponse get(@PathVariable UUID agentId, HttpServletRequest servletRequest) {
		return agentService.get(ProjectContext.requireProjectId(servletRequest, true), agentId);
	}

	@Operation(summary = "Update agent")
	@PutMapping("/{agentId}")
	public AgentResponse update(@PathVariable UUID agentId, @Valid @RequestBody AgentUpdateRequest request, HttpServletRequest servletRequest) {
		return agentService.update(ProjectContext.requireProjectId(servletRequest, true), agentId, request);
	}

	@Operation(summary = "Update agent status", description = "Sets agent status (ACTIVE/DISABLED). DISABLED is treated as soft-deleted in list endpoints.")
	@PatchMapping("/{agentId}/status")
	public AgentResponse updateStatus(@PathVariable UUID agentId,
								 @Valid @RequestBody AgentStatusUpdateRequest request,
								 HttpServletRequest servletRequest) {
		return agentService.updateStatus(ProjectContext.requireProjectId(servletRequest, true), agentId, request);
	}

	@Operation(
		summary = "Rotate agent client secret",
		description = "Generates a new client secret. The previous secret is immediately invalidated and the new one is shown only once."
	)
	@PostMapping("/{agentId}/rotate-secret")
	@ResponseStatus(HttpStatus.CREATED)
	public RotateClientSecretResponse rotateSecret(@PathVariable UUID agentId, HttpServletRequest servletRequest) {
		return agentService.rotateClientSecret(ProjectContext.requireProjectId(servletRequest, true), agentId);
	}

	@Operation(summary = "Delete agent (soft-delete)", description = "Soft-deletes the agent by setting status=DISABLED. No hard delete is performed.")
	@DeleteMapping("/{agentId}")
	public AgentResponse delete(@PathVariable UUID agentId, HttpServletRequest servletRequest) {
		return agentService.softDelete(ProjectContext.requireProjectId(servletRequest, true), agentId);
	}
}
