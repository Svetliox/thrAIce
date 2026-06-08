package com.thrAIce.mvp.auth.observability;

import com.thrAIce.mvp.audit.application.AuditWriteService;
import com.thrAIce.mvp.audit.domain.AuditActorType;
import com.thrAIce.mvp.audit.domain.AuditEventType;
import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class AuthAuditService {
	private static final Logger log = LoggerFactory.getLogger(AuthAuditService.class);
	private static final UUID NIL_UUID = new UUID(0L, 0L);
	private static final UUID DEFAULT_PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private final AuditWriteService auditWriteService;

	public AuthAuditService(AuditWriteService auditWriteService) {
		this.auditWriteService = auditWriteService;
	}

	public void auditAuthenticationSuccess(UUID requestId, UUID actorId, UUID projectId, String authMethod) {
		UUID effectiveProjectId = normalizeProjectId(projectId);
		AuditEventEntity e = AuditWriteService.base(requestId, effectiveProjectId, AuditActorType.AGENT.name(), actorId, null, AuditEventType.AUTHENTICATION.name());
		e.setDecision("ALLOW");
		e.setMetadata(Map.of(
				"component", "auth",
				"authMethod", authMethod,
				"result", "SUCCESS"
		));
		auditWriteService.tryAppend(e);
		log.info("audit.authentication requestId={} actorId={} projectId={} method={} result=SUCCESS", requestId, actorId, effectiveProjectId, authMethod);
	}

	public void auditAuthenticationFailure(UUID requestId, String authMethod, String reason) {
		UUID unknownActor = NIL_UUID;
		UUID unknownProject = DEFAULT_PROJECT_ID;
		AuditEventEntity e = AuditWriteService.base(requestId, unknownProject, AuditActorType.SYSTEM.name(), unknownActor, null, AuditEventType.AUTHENTICATION.name());
		e.setDecision("DENY");
		e.setReasonCode("AUTH_FAILED");
		e.setMetadata(Map.of(
				"component", "auth",
				"authMethod", authMethod,
				"result", "FAILURE",
				"reason", reason
		));
		auditWriteService.tryAppend(e);
		log.info("audit.authentication requestId={} method={} result=FAILURE reason={}", requestId, authMethod, reason);
	}

	private UUID normalizeProjectId(UUID projectId) {
		if (projectId == null || NIL_UUID.equals(projectId)) {
			return DEFAULT_PROJECT_ID;
		}
		return projectId;
	}
}

