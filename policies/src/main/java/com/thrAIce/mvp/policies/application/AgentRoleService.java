package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.common.domain.ConflictException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import com.thrAIce.mvp.policies.domain.RoleStatus;
import com.thrAIce.mvp.policies.infrastructure.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AgentRoleService {
	private final RoleRepository roleRepository;
	private final AgentRoleRepository agentRoleRepository;

	@Transactional
	public void assign(UUID projectId, UUID agentId, UUID roleId) {
		RoleEntity role = roleRepository.findByProjectIdAndId(projectId, roleId)
				.orElseThrow(() -> new NotFoundException("Role not found: " + roleId));
		if (role.getStatus() != RoleStatus.ACTIVE) {
			throw new ConflictException("Role is not ACTIVE: " + roleId);
		}
		if (agentRoleRepository.existsByProjectIdAndIdAgentIdAndIdRoleId(projectId, agentId, roleId)) {
			throw new ConflictException("Agent already has role: agentId=" + agentId + " roleId=" + roleId);
		}
		AgentRoleEntity entity = new AgentRoleEntity();
		entity.setId(new AgentRoleId(agentId, roleId));
		entity.setProjectId(projectId);
		agentRoleRepository.save(entity);
	}

	@Transactional
	public void unassign(UUID projectId, UUID agentId, UUID roleId) {
		agentRoleRepository.deleteAllByProjectIdAndIdAgentIdAndIdRoleId(projectId, agentId, roleId);
	}
}

