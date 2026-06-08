package com.thrAIce.mvp.agents.infrastructure.persistence;

import com.thrAIce.mvp.agents.domain.AgentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AgentRepository extends JpaRepository<AgentEntity, UUID> {
	@Query(value = "select exists (select 1 from projects p where p.project_id = :projectId)", nativeQuery = true)
	boolean existsProjectById(@Param("projectId") UUID projectId);

	boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);
	Optional<AgentEntity> findByProjectIdAndName(UUID projectId, String name);
	Optional<AgentEntity> findByProjectIdAndClientIdIgnoreCase(UUID projectId, String clientId);
	Optional<AgentEntity> findByClientIdIgnoreCase(String clientId);
	Page<AgentEntity> findAllByProjectIdAndStatus(UUID projectId, AgentStatus status, Pageable pageable);
	Page<AgentEntity> findByProjectId(UUID projectId, Pageable pageable);
	Optional<AgentEntity> findByProjectIdAndId(UUID projectId, UUID id);
}
