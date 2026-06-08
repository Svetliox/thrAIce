package com.thrAIce.mvp.policies.api;

import com.thrAIce.mvp.common.api.PageResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.policies.api.dto.RoleCreateRequest;
import com.thrAIce.mvp.policies.api.dto.RoleResponse;
import com.thrAIce.mvp.policies.api.dto.RoleStatusUpdateRequest;
import com.thrAIce.mvp.policies.api.dto.RoleUpdateRequest;
import com.thrAIce.mvp.policies.application.RoleService;
import com.thrAIce.mvp.policies.domain.RoleStatus;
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
@RequestMapping({"/api/v1/roles", "/api/v1/projects/{projectId}/roles"})
@RequiredArgsConstructor
@Tag(name = "Roles", description = "RBAC roles used by the policy engine")
public class RoleController {
	private final RoleService roleService;

	@Operation(summary = "Create role")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public RoleResponse create(@Valid @RequestBody RoleCreateRequest request, HttpServletRequest servletRequest) {
		return roleService.create(ProjectContext.requireProjectId(servletRequest, true), request);
	}

	@Operation(summary = "List roles", description = "Returns a paginated list of roles. By default only ACTIVE roles are returned; pass status=DISABLED to include soft-deleted roles.")
	@GetMapping
	public PageResponse<RoleResponse> list(
			HttpServletRequest servletRequest,
			@Parameter(description = "Pagination information", example = "page=0&size=20&sort=createdAt,desc")
			@PageableDefault(size = 20, sort = "createdAt") Pageable pageable,
			@Parameter(description = "Optional status filter. If omitted, defaults to ACTIVE.")
			@RequestParam(required = false) RoleStatus status
	) {
		Page<RoleResponse> page = roleService.list(ProjectContext.requireProjectId(servletRequest, true), pageable, status);
		return new PageResponse<>(page.getContent(), page.getTotalElements(), page.getTotalPages(), page.getSize(), page.getNumber());
	}

	@Operation(summary = "Get role")
	@GetMapping("/{roleId}")
	public RoleResponse get(@PathVariable UUID roleId, HttpServletRequest servletRequest) {
		return roleService.get(ProjectContext.requireProjectId(servletRequest, true), roleId);
	}

	@Operation(summary = "Update role")
	@PutMapping("/{roleId}")
	public RoleResponse update(@PathVariable UUID roleId, @Valid @RequestBody RoleUpdateRequest request, HttpServletRequest servletRequest) {
		return roleService.update(ProjectContext.requireProjectId(servletRequest, true), roleId, request);
	}

	@Operation(summary = "Update role status", description = "Sets role status (ACTIVE/DISABLED). DISABLED is treated as soft-deleted in list endpoints.")
	@PatchMapping("/{roleId}/status")
	public RoleResponse updateStatus(@PathVariable UUID roleId, @Valid @RequestBody RoleStatusUpdateRequest request, HttpServletRequest servletRequest) {
		return roleService.updateStatus(ProjectContext.requireProjectId(servletRequest, true), roleId, request);
	}

	@Operation(summary = "Delete role (soft-delete)", description = "Soft-deletes the role by setting status=DISABLED. No hard delete is performed.")
	@DeleteMapping("/{roleId}")
	public RoleResponse delete(@PathVariable UUID roleId, HttpServletRequest servletRequest) {
		return roleService.softDelete(ProjectContext.requireProjectId(servletRequest, true), roleId);
	}
}

