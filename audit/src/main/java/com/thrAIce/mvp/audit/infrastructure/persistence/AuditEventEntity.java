package com.thrAIce.mvp.audit.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
public class AuditEventEntity {
	@Id
	@Column(name = "event_id", nullable = false)
	private UUID eventId;

	@Column(name = "ts", nullable = false)
	private OffsetDateTime timestamp;

	@Column(name = "event_type", nullable = false, length = 64)
	private String eventType;

	@Column(name = "project_id", nullable = false)
	private UUID projectId;

	@Column(name = "actor_type", nullable = false, length = 32)
	private String actorType;

	@Column(name = "actor_id", nullable = false)
	private UUID actorId;

	@Column(name = "tool_id")
	private UUID toolId;

	@Column(name = "request_id", nullable = false)
	private UUID requestId;

	@Column(name = "decision", length = 16)
	private String decision;

	@Column(name = "reason_code", length = 64)
	private String reasonCode;

	@Column(name = "latency_ms")
	private Long latencyMs;

	@Column(name = "http_status")
	private Integer httpStatus;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "metadata", nullable = false)
	private Map<String, Object> metadata = new HashMap<>();

	public UUID getEventId() {
		return eventId;
	}

	public void setEventId(UUID eventId) {
		this.eventId = eventId;
	}

	public OffsetDateTime getTimestamp() {
		return timestamp;
	}

	public void setTimestamp(OffsetDateTime timestamp) {
		this.timestamp = timestamp;
	}

	public String getEventType() {
		return eventType;
	}

	public void setEventType(String eventType) {
		this.eventType = eventType;
	}

	public UUID getProjectId() {
		return projectId;
	}

	public void setProjectId(UUID projectId) {
		this.projectId = projectId;
	}

	public String getActorType() {
		return actorType;
	}

	public void setActorType(String actorType) {
		this.actorType = actorType;
	}

	public UUID getActorId() {
		return actorId;
	}

	public void setActorId(UUID actorId) {
		this.actorId = actorId;
	}

	public UUID getToolId() {
		return toolId;
	}

	public void setToolId(UUID toolId) {
		this.toolId = toolId;
	}


	public UUID getRequestId() {
		return requestId;
	}

	public void setRequestId(UUID requestId) {
		this.requestId = requestId;
	}

	public String getDecision() {
		return decision;
	}

	public void setDecision(String decision) {
		this.decision = decision;
	}

	public String getReasonCode() {
		return reasonCode;
	}

	public void setReasonCode(String reasonCode) {
		this.reasonCode = reasonCode;
	}

	public Long getLatencyMs() {
		return latencyMs;
	}

	public void setLatencyMs(Long latencyMs) {
		this.latencyMs = latencyMs;
	}

	public Integer getHttpStatus() {
		return httpStatus;
	}

	public void setHttpStatus(Integer httpStatus) {
		this.httpStatus = httpStatus;
	}

	public Map<String, Object> getMetadata() {
		return metadata;
	}

	public void setMetadata(Map<String, Object> metadata) {
		this.metadata = metadata != null ? metadata : new HashMap<>();
	}
}
