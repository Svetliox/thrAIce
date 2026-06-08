package com.thrAIce.mvp.tools.api;

import com.thrAIce.mvp.common.api.PageResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.tools.api.dto.*;
import com.thrAIce.mvp.tools.application.ToolService;
import com.thrAIce.mvp.tools.domain.ToolStatus;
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
@RequestMapping({"/api/v1/tools", "/api/v1/projects/{projectId}/tools"})
@RequiredArgsConstructor
@Tag(name = "Tools", description = "Tool registration and metadata")
public class ToolController {

	private final ToolService toolService;

	@Operation(summary = "Create tool")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ToolResponse create(@Valid @RequestBody ToolCreateRequest request, HttpServletRequest servletRequest) {
		return toolService.create(ProjectContext.requireProjectId(servletRequest, true), request);
	}

	@Operation(summary = "List tools", description = "Returns a paginated list of tools. By default only ACTIVE tools are returned; pass status=DISABLED to include soft-deleted tools.")
	@GetMapping
	public PageResponse<ToolResponse> list(
			HttpServletRequest servletRequest,
			@Parameter(description = "Pagination information", example = "page=0&size=20&sort=createdAt,desc")
			@PageableDefault(size = 20, sort = "createdAt") Pageable pageable,
			@Parameter(description = "Optional status filter. If omitted, defaults to ACTIVE.")
			@RequestParam(required = false) ToolStatus status
	) {
		Page<ToolResponse> page = toolService.list(ProjectContext.requireProjectId(servletRequest, true), pageable, status);
		return new PageResponse<>(page.getContent(), page.getTotalElements(), page.getTotalPages(), page.getSize(), page.getNumber());
	}

	@Operation(summary = "Get tool", description = "Fetch a single tool by id.")
	@GetMapping("/{toolId}")
	public ToolResponse get(@PathVariable UUID toolId, HttpServletRequest servletRequest) {
		return toolService.get(ProjectContext.requireProjectId(servletRequest, true), toolId);
	}

	@Operation(summary = "Update tool")
	@PutMapping("/{toolId}")
	public ToolResponse update(@PathVariable UUID toolId, @Valid @RequestBody ToolUpdateRequest request, HttpServletRequest servletRequest) {
		return toolService.update(ProjectContext.requireProjectId(servletRequest, true), toolId, request);
	}

	@Operation(summary = "Update tool status", description = "Sets tool status (ACTIVE/DISABLED). DISABLED is treated as soft-deleted in list endpoints.")
	@PatchMapping("/{toolId}/status")
	public ToolResponse updateStatus(@PathVariable UUID toolId,
								 @Valid @RequestBody ToolStatusUpdateRequest request,
								 HttpServletRequest servletRequest) {
		return toolService.updateStatus(ProjectContext.requireProjectId(servletRequest, true), toolId, request);
	}

	@Operation(summary = "Delete tool (soft-delete)", description = "Soft-deletes the tool by setting status=DISABLED. No hard delete is performed.")
	@DeleteMapping("/{toolId}")
	public ToolResponse delete(@PathVariable UUID toolId, HttpServletRequest servletRequest) {
		return toolService.softDelete(ProjectContext.requireProjectId(servletRequest, true), toolId);
	}

	@Operation(summary = "Test tool connection",
			description = "Validates tool configuration and authenticates credentials (does not make actual HTTP call)")
	@PostMapping("/{toolId}/test-connection")
	public TestConnectionResponse testConnection(@PathVariable UUID toolId, HttpServletRequest servletRequest) {
		return toolService.testConnection(ProjectContext.requireProjectId(servletRequest, true), toolId);
	}
}
