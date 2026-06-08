package com.thrAIce.mvp.policies.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleToolPolicyRepository extends JpaRepository<RoleToolPolicyEntity, UUID> {
	Optional<RoleToolPolicyEntity> findByProjectIdAndRoleIdAndToolId(UUID projectId, UUID roleId, UUID toolId);
	List<RoleToolPolicyEntity> findAllByProjectIdAndRoleIdInAndToolId(UUID projectId, List<UUID> roleIds, UUID toolId);
	long deleteByProjectIdAndRoleIdAndToolId(UUID projectId, UUID roleId, UUID toolId);

	/**
	 * Find role-tool policies by role names (for JWT-based policy evaluation)
	 */
	@Query("""
		SELECT rtp FROM RoleToolPolicyEntity rtp
		JOIN RoleEntity r ON rtp.roleId = r.id
		WHERE rtp.projectId = :projectId
		AND r.name IN :roleNames
		AND rtp.toolId = :toolId
		AND r.status = 'ACTIVE'
		""")
	List<RoleToolPolicyEntity> findByProjectIdAndRoleNamesAndToolId(
			@Param("projectId") UUID projectId,
			@Param("roleNames") List<String> roleNames,
			@Param("toolId") UUID toolId
	);
}

