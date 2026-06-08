package com.thrAIce.mvp.auth.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdminUserRepository extends JpaRepository<AdminUserEntity, UUID> {
	Optional<AdminUserEntity> findByUsernameIgnoreCase(String username);
}

