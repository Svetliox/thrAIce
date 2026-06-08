package com.thrAIce.mvp.audit.application;

import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventEntity;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.UUID;

public final class AuditEventSpecs {
	private AuditEventSpecs() {
	}

	public static Specification<AuditEventEntity> tsBetween(OffsetDateTime fromInclusive, OffsetDateTime toExclusive) {
		return (root, query, cb) -> cb.between(root.get("timestamp"), fromInclusive, toExclusive);
	}

	public static Specification<AuditEventEntity> projectId(UUID projectId) {
		return (root, query, cb) -> cb.equal(root.get("projectId"), projectId);
	}

	public static Specification<AuditEventEntity> agentId(UUID agentId) {
		return (root, query, cb) -> cb.equal(root.get("actorId"), agentId);
	}

	public static Specification<AuditEventEntity> toolId(UUID toolId) {
		return (root, query, cb) -> cb.equal(root.get("toolId"), toolId);
	}

	public static Specification<AuditEventEntity> requestId(UUID requestId) {
		return (root, query, cb) -> cb.equal(root.get("requestId"), requestId);
	}

	public static Specification<AuditEventEntity> eventType(String eventType) {
		return (root, query, cb) -> cb.equal(root.get("eventType"), eventType);
	}

	public static Specification<AuditEventEntity> decision(String decision) {
		return (root, query, cb) -> cb.equal(root.get("decision"), decision);
	}
}

