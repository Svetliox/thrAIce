package com.thrAIce.mvp.audit.application;

import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventEntity;
import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditWriteService {
	private static final Logger log = LoggerFactory.getLogger(AuditWriteService.class);

	private static final int BUFFER_CAPACITY = 1_000;

	private final AuditEventRepository repo;
	private final AuditMetadataMasker masker = new AuditMetadataMasker();
	private final Deque<AuditEventEntity> buffer = new ArrayDeque<>();

	/**
	 * Fail-open write: never throw to callers.
	 *
	 * Behavior on DB failure:
	 * - best-effort enqueue into bounded in-memory buffer
	 * - drops oldest when full
	 */
	public void tryAppend(AuditEventEntity e) {
		try {
			validate(e);
			e.setMetadata(masker.mask(e.getMetadata()));
			repo.save(e);
			flushSomeBuffered(25);
		} catch (DataAccessException ex) {
			bufferBestEffort(e);
			log.warn("audit.persist.failed eventId={} requestId={} type={} msg={}",
				e != null ? e.getEventId() : null,
				e != null ? e.getRequestId() : null,
				e != null ? e.getEventType() : null,
				ex.getMessage());
		} catch (Exception ex) {
			bufferBestEffort(e);
			log.warn("audit.persist.failed.unexpected eventId={} requestId={} type={} msg={}",
				e != null ? e.getEventId() : null,
				e != null ? e.getRequestId() : null,
				e != null ? e.getEventType() : null,
				ex.getMessage());
		}
	}

	private void bufferBestEffort(AuditEventEntity e) {
		if (e == null) return;
		synchronized (buffer) {
			if (buffer.size() >= BUFFER_CAPACITY) {
				buffer.pollFirst();
			}
			buffer.addLast(e);
		}
	}

	private void flushSomeBuffered(int max) {
		int flushed = 0;
		while (flushed < max) {
			AuditEventEntity next;
			synchronized (buffer) {
				next = buffer.pollFirst();
			}
			if (next == null) return;
			try {
				repo.save(next);
				flushed++;
			} catch (Exception ex) {
				// Put back once; avoid tight loops.
				bufferBestEffort(next);
				return;
			}
		}
	}

	private void validate(AuditEventEntity e) {
		if (e == null) throw new IllegalArgumentException("event is required");
		req(e.getEventId(), "eventId");
		req(e.getTimestamp(), "timestamp");
		req(e.getEventType(), "eventType");
		req(e.getProjectId(), "projectId");
		req(e.getActorType(), "actorType");
		req(e.getActorId(), "actorId");
		req(e.getRequestId(), "requestId");
		if (e.getMetadata() == null) {
			e.setMetadata(Map.of());
		}
	}

	private static void req(Object v, String name) {
		if (v == null) throw new IllegalArgumentException(name + " is required");
		if (v instanceof String s && s.isBlank()) throw new IllegalArgumentException(name + " is required");
	}

	public static AuditEventEntity base(UUID requestId, UUID projectId, String actorType, UUID actorId, UUID toolId, String eventType) {
		AuditEventEntity e = new AuditEventEntity();
		e.setEventId(UUID.randomUUID());
		e.setTimestamp(OffsetDateTime.now());
		e.setRequestId(requestId);
		e.setProjectId(projectId);
		e.setActorType(actorType);
		e.setActorId(actorId);
		e.setToolId(toolId);
		e.setEventType(eventType);
		return e;
	}
}
