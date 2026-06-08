package com.thrAIce.mvp.agents.infrastructure.persistence;

import com.thrAIce.mvp.agents.domain.AgentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agents",
		uniqueConstraints = {
				@UniqueConstraint(name = "uq_agents_project_name", columnNames = {"project_id", "name"}),
				@UniqueConstraint(name = "uq_agents_project_client_id", columnNames = {"project_id", "client_id"})
		})
@Getter
@Setter
public class AgentEntity {

	@Id
	@GeneratedValue
	@UuidGenerator
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "project_id", nullable = false)
	private UUID projectId;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "description", columnDefinition = "text")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 32)
	private AgentStatus status;

	@Column(name = "client_id", nullable = false, length = 120)
	private String clientId;

	@Column(name = "client_secret_hash", length = 512)
	private String clientSecretHash;

	@Column(name = "token_expiration_seconds", nullable = false)
	private Integer tokenExpirationSeconds;

	@Column(name = "client_secret_last_rotated_at")
	private OffsetDateTime clientSecretLastRotatedAt;

	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	@PrePersist
	void prePersist() {
		OffsetDateTime now = OffsetDateTime.now();
		if (status == null) {
			status = AgentStatus.ACTIVE;
		}
		if (tokenExpirationSeconds == null) {
			tokenExpirationSeconds = 3600;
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

