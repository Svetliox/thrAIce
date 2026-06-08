package com.thrAIce.mvp.auth.application;

import com.thrAIce.mvp.auth.api.dto.ProjectCreateRequest;
import com.thrAIce.mvp.auth.api.dto.ProjectResponse;
import com.thrAIce.mvp.auth.domain.ProjectStatus;
import com.thrAIce.mvp.auth.infrastructure.persistence.ProjectEntity;
import com.thrAIce.mvp.auth.infrastructure.persistence.ProjectRepository;
import com.thrAIce.mvp.common.domain.ConflictException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {
	private final ProjectRepository projectRepository;

	@Transactional
	public ProjectResponse create(ProjectCreateRequest request) {
		if (projectRepository.existsByNameIgnoreCase(request.name())) {
			throw new ConflictException("Project with name already exists: " + request.name());
		}
		ProjectEntity entity = new ProjectEntity();
		entity.setName(request.name().trim());
		entity.setDescription(request.description() != null ? request.description().trim() : null);
		return toResponse(projectRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public Page<ProjectResponse> list(Pageable pageable) {
		return projectRepository.findAll(pageable).map(this::toResponse);
	}

	@Transactional(readOnly = true)
	public ProjectResponse get(UUID projectId) {
		return toResponse(getEntity(projectId));
	}

	@Transactional
	public ProjectResponse updateStatus(UUID projectId, ProjectStatus status) {
		ProjectEntity entity = getEntity(projectId);
		entity.setStatus(status);
		return toResponse(projectRepository.save(entity));
	}

	private ProjectEntity getEntity(UUID projectId) {
		return projectRepository.findById(projectId)
				.orElseThrow(() -> new NotFoundException("Project not found: " + projectId));
	}

	private ProjectResponse toResponse(ProjectEntity entity) {
		return new ProjectResponse(
				entity.getProjectId(),
				entity.getName(),
				entity.getDescription(),
				entity.getStatus(),
				entity.getCreatedAt(),
				entity.getUpdatedAt()
		);
	}
}

