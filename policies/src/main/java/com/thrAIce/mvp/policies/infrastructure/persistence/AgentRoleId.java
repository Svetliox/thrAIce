package com.thrAIce.mvp.policies.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class AgentRoleId implements Serializable {
	@Column(name = "agent_id", nullable = false)
	private UUID agentId;

	@Column(name = "role_id", nullable = false)
	private UUID roleId;

	public AgentRoleId() {
	}

	public AgentRoleId(UUID agentId, UUID roleId) {
		this.agentId = agentId;
		this.roleId = roleId;
	}

	public UUID getAgentId() {
		return agentId;
	}

	public UUID getRoleId() {
		return roleId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		AgentRoleId that = (AgentRoleId) o;
		return Objects.equals(agentId, that.agentId) && Objects.equals(roleId, that.roleId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(agentId, roleId);
	}
}
