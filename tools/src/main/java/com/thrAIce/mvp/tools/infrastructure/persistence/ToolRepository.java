package com.thrAIce.mvp.tools.infrastructure.persistence;

import com.thrAIce.mvp.tools.domain.ToolStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ToolRepository extends JpaRepository<ToolEntity, UUID> {
	boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);

	Page<ToolEntity> findAllByProjectIdAndStatus(UUID projectId, ToolStatus status, Pageable pageable);

	Optional<ToolEntity> findByProjectIdAndName(UUID projectId, String name);
	Optional<ToolEntity> findByProjectIdAndId(UUID projectId, UUID id);
}
