package com.thrAIce.mvp.auth.api;

import com.thrAIce.mvp.auth.api.dto.ProjectCreateRequest;
import com.thrAIce.mvp.auth.api.dto.ProjectResponse;
import com.thrAIce.mvp.auth.api.dto.ProjectStatusUpdateRequest;
import com.thrAIce.mvp.auth.application.ProjectService;
import com.thrAIce.mvp.common.api.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "Global project administration")
public class ProjectAdminController {

	private final ProjectService projectService;

	@Operation(summary = "Create project")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ProjectResponse create(@Valid @RequestBody ProjectCreateRequest request) {
		return projectService.create(request);
	}

	@Operation(summary = "List projects")
	@GetMapping
	public PageResponse<ProjectResponse> list(@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
		Page<ProjectResponse> page = projectService.list(pageable);
		return new PageResponse<>(page.getContent(), page.getTotalElements(), page.getTotalPages(), page.getSize(), page.getNumber());
	}

	@Operation(summary = "Get project")
	@GetMapping("/{projectId}")
	public ProjectResponse get(@PathVariable UUID projectId) {
		return projectService.get(projectId);
	}

	@Operation(summary = "Update project status")
	@PatchMapping("/{projectId}/status")
	public ProjectResponse updateStatus(@PathVariable UUID projectId, @Valid @RequestBody ProjectStatusUpdateRequest request) {
		return projectService.updateStatus(projectId, request.status());
	}
}

