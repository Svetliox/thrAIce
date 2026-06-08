package com.thrAIce.mvp.policies.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agent_roles")
@Getter
@Setter
public class AgentRoleEntity {
	@EmbeddedId
	private AgentRoleId id;

	@Column(name = "project_id", nullable = false)
	private UUID projectId;

	@Column(name = "assigned_at", nullable = false)
	private OffsetDateTime assignedAt;

	@PrePersist
	void prePersist() {
		if (assignedAt == null) {
			assignedAt = OffsetDateTime.now();
		}
	}
}

