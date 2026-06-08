package com.thrAIce.mvp.policies.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AgentToolPolicyRepository extends JpaRepository<AgentToolPolicyEntity, UUID> {
	Optional<AgentToolPolicyEntity> findByProjectIdAndAgentIdAndToolId(UUID projectId, UUID agentId, UUID toolId);
	Page<AgentToolPolicyEntity> findAllByProjectIdAndAgentId(UUID projectId, UUID agentId, Pageable pageable);
	Page<AgentToolPolicyEntity> findAllByProjectIdAndToolId(UUID projectId, UUID toolId, Pageable pageable);
	Page<AgentToolPolicyEntity> findAllByProjectId(UUID projectId, Pageable pageable);
	long deleteByProjectIdAndAgentIdAndToolId(UUID projectId, UUID agentId, UUID toolId);
}

