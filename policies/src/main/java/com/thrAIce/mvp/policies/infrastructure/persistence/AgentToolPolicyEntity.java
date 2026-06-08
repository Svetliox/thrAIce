package com.thrAIce.mvp.policies.infrastructure.persistence;

import com.thrAIce.mvp.policies.domain.PolicyEffect;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "agent_tool_policies",
		uniqueConstraints = @UniqueConstraint(name = "uq_agent_tool_policy_project_agent_tool", columnNames = {"project_id", "agent_id", "tool_id"})
)
@Getter
@Setter
public class AgentToolPolicyEntity {
	@Id
	@GeneratedValue
	@UuidGenerator
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "project_id", nullable = false)
	private UUID projectId;

	@Column(name = "agent_id", nullable = false)
	private UUID agentId;

	@Column(name = "tool_id", nullable = false)
	private UUID toolId;

	@Enumerated(EnumType.STRING)
	@Column(name = "effect", nullable = false, length = 16)
	private PolicyEffect effect;

	@Column(name = "condition_expression", length = 512)
	private String conditionExpression;

	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt;

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = OffsetDateTime.now();
		}
	}
}

