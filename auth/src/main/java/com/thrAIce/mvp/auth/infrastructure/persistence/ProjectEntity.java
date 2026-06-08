package com.thrAIce.mvp.auth.infrastructure.persistence;

import com.thrAIce.mvp.auth.domain.ProjectStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "projects")
@Getter
@Setter
public class ProjectEntity {
	@Id
	@Column(name = "project_id", nullable = false)
	private UUID projectId;

	@Column(name = "name", nullable = false, length = 128, unique = true)
	private String name;

	@Column(name = "description", length = 1024)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 32)
	private ProjectStatus status;

	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	@PrePersist
	void prePersist() {
		OffsetDateTime now = OffsetDateTime.now();
		if (projectId == null) {
			projectId = UUID.randomUUID();
		}
		if (status == null) {
			status = ProjectStatus.ACTIVE;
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

