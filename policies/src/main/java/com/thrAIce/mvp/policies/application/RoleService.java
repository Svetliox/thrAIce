package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.common.domain.ConflictException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import com.thrAIce.mvp.policies.api.dto.RoleCreateRequest;
import com.thrAIce.mvp.policies.api.dto.RoleResponse;
import com.thrAIce.mvp.policies.api.dto.RoleStatusUpdateRequest;
import com.thrAIce.mvp.policies.api.dto.RoleUpdateRequest;
import com.thrAIce.mvp.policies.domain.RoleStatus;
import com.thrAIce.mvp.policies.infrastructure.persistence.RoleEntity;
import com.thrAIce.mvp.policies.infrastructure.persistence.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleService {
	private final RoleRepository roleRepository;
	private final RoleMapper roleMapper;

	@Transactional
	public RoleResponse create(UUID projectId, RoleCreateRequest request) {
		if (roleRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
			throw new ConflictException("Role with name already exists: " + request.name());
		}
		RoleEntity entity = roleMapper.fromCreate(request);
		entity.setProjectId(projectId);
		entity = roleRepository.save(entity);
		return roleMapper.toResponse(entity);
	}

	@Transactional(readOnly = true)
	public Page<RoleResponse> list(UUID projectId, Pageable pageable, RoleStatus status) {
		RoleStatus effectiveStatus = (status == null) ? RoleStatus.ACTIVE : status;
		return roleRepository.findAllByProjectIdAndStatus(projectId, effectiveStatus, pageable).map(roleMapper::toResponse);
	}

	@Transactional(readOnly = true)
	public RoleResponse get(UUID projectId, UUID roleId) {
		return roleMapper.toResponse(getEntity(projectId, roleId));
	}

	@Transactional
	public RoleResponse update(UUID projectId, UUID roleId, RoleUpdateRequest request) {
		RoleEntity entity = getEntity(projectId, roleId);
		if (!entity.getName().equalsIgnoreCase(request.name())
				&& roleRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
			throw new ConflictException("Role with name already exists: " + request.name());
		}
		roleMapper.updateEntity(entity, request);
		return roleMapper.toResponse(roleRepository.save(entity));
	}

	@Transactional
	public RoleResponse updateStatus(UUID projectId, UUID roleId, RoleStatusUpdateRequest request) {
		RoleEntity entity = getEntity(projectId, roleId);
		entity.setStatus(request.status());
		return roleMapper.toResponse(roleRepository.save(entity));
	}

	@Transactional
	public RoleResponse softDelete(UUID projectId, UUID roleId) {
		RoleEntity entity = getEntity(projectId, roleId);
		entity.setStatus(RoleStatus.DISABLED);
		return roleMapper.toResponse(roleRepository.save(entity));
	}

	RoleEntity getEntity(UUID projectId, UUID roleId) {
		return roleRepository.findByProjectIdAndId(projectId, roleId)
				.orElseThrow(() -> new NotFoundException("Role not found: " + roleId));
	}
}

