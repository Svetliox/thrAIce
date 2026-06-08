package com.thrAIce.mvp.policies.infrastructure.persistence;

import com.thrAIce.mvp.policies.domain.RoleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<RoleEntity, UUID> {
	boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);
	Optional<RoleEntity> findByProjectIdAndIdAndStatus(UUID projectId, UUID id, RoleStatus status);
	Page<RoleEntity> findAllByProjectIdAndStatus(UUID projectId, RoleStatus status, Pageable pageable);
	Optional<RoleEntity> findByProjectIdAndId(UUID projectId, UUID id);

	@Query("select r.id from RoleEntity r where r.projectId = :projectId and r.id in :roleIds and r.status = :status")
	List<UUID> findIdsByProjectIdAndIdInAndStatus(@Param("projectId") UUID projectId, @Param("roleIds") List<UUID> roleIds, @Param("status") RoleStatus status);

	@Query("select r.name from RoleEntity r where r.projectId = :projectId and r.id in :roleIds and r.status = 'ACTIVE'")
	List<String> findActiveRoleNamesByProjectIdAndIds(@Param("projectId") UUID projectId, @Param("roleIds") List<UUID> roleIds);
}
