package com.thrAIce.mvp.auth.infrastructure.persistence;

import com.thrAIce.mvp.auth.domain.AdminType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "admin_users")
@Getter
@Setter
public class AdminUserEntity {
	@Id
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "username", nullable = false, length = 120, unique = true)
	private String username;

	@Column(name = "password_hash", nullable = false, length = 512)
	private String passwordHash;

	@Column(name = "display_name", nullable = false, length = 180)
	private String displayName;

	@Column(name = "status", nullable = false, length = 32)
	private String status;

	@Enumerated(EnumType.STRING)
	@Column(name = "admin_type", nullable = false, length = 32)
	private AdminType adminType;

	@Column(name = "allowed_project_ids_csv", length = 4000)
	private String allowedProjectIdsCsv;

	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	@PrePersist
	void prePersist() {
		OffsetDateTime now = OffsetDateTime.now();
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (adminType == null) {
			adminType = AdminType.GLOBAL_ADMIN;
		}
		if (createdAt == null) {
			createdAt = now;
		}
		updatedAt = now;
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = OffsetDateTime.now();
	}
}

