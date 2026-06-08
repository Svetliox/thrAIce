package com.thrAIce.mvp.policies.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgentRoleRepository extends JpaRepository<AgentRoleEntity, AgentRoleId> {
	boolean existsByProjectIdAndIdAgentIdAndIdRoleId(UUID projectId, UUID agentId, UUID roleId);
	List<AgentRoleEntity> findAllByProjectIdAndIdAgentId(UUID projectId, UUID agentId);
	long deleteAllByProjectIdAndIdAgentIdAndIdRoleId(UUID projectId, UUID agentId, UUID roleId);
}

