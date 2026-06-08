package com.thrAIce.mvp.audit.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, UUID>, JpaSpecificationExecutor<AuditEventEntity> {
	List<AuditEventEntity> findAllByProjectIdAndRequestIdOrderByTimestampAsc(UUID projectId, UUID requestId);

	Page<AuditEventEntity> findAllByProjectIdAndTimestampBetween(UUID projectId, OffsetDateTime fromInclusive, OffsetDateTime toExclusive, Pageable pageable);
}
