package com.thrAIce.mvp.auth.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProjectRepository extends JpaRepository<ProjectEntity, UUID> {
	boolean existsByNameIgnoreCase(String name);
}

