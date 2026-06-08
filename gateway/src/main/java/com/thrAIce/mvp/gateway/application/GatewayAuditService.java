package com.thrAIce.mvp.gateway.application;

import com.thrAIce.mvp.audit.application.AuditWriteService;
import com.thrAIce.mvp.audit.domain.AuditEventType;
import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventEntity;
import com.thrAIce.mvp.gateway.domain.ExecutionContext;
import com.thrAIce.mvp.policies.application.PolicyEvaluationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class GatewayAuditService {
	private static final Logger log = LoggerFactory.getLogger(GatewayAuditService.class);

	private final AuditWriteService auditWriteService;

	public GatewayAuditService(AuditWriteService auditWriteService) {
		this.auditWriteService = auditWriteService;
	}

	public void auditAuthorization(ExecutionContext ctx, PolicyEvaluationResult decision, String requestHash) {
		log.info("audit.authorization requestId={} agentId={} toolId={} projectId={} decision={} reason={}",
				ctx.requestId(), ctx.agentId(), ctx.toolId(), ctx.projectId(), decision.decision(), decision.reason());

		AuditEventEntity e = AuditWriteService.base(
				ctx.requestId(), ctx.projectId(), ctx.actorType(), ctx.agentId(), ctx.toolId(), AuditEventType.AUTHORIZATION.name());
		e.setDecision(decision.decision().name());
		e.setReasonCode(decision.reason().name());
		e.setMetadata(Map.of(
				"component", "gateway",
				"kind", "policy_decision",
				"requestHash", requestHash,
				"explanation", decision.explanation() != null ? decision.explanation() : "",
				"matchedPolicySource", decision.matchedPolicySource() != null ? decision.matchedPolicySource() : "",
				"matchedPolicyId", decision.matchedPolicyId() != null ? decision.matchedPolicyId().toString() : ""
		));
		auditWriteService.tryAppend(e);
	}

	public void auditExecutionStarted(ExecutionContext ctx, String requestHash) {
		log.info("audit.execution requestId={} agentId={} toolId={} projectId={} event=STARTED", ctx.requestId(), ctx.agentId(), ctx.toolId(), ctx.projectId());

		AuditEventEntity e = AuditWriteService.base(
				ctx.requestId(), ctx.projectId(), ctx.actorType(), ctx.agentId(), ctx.toolId(), AuditEventType.EXECUTION_START.name());
		e.setMetadata(Map.of(
				"component", "gateway",
				"requestHash", requestHash
		));
		auditWriteService.tryAppend(e);
	}

	public void auditExecutionSucceeded(ExecutionContext ctx, Integer httpStatus, String requestHash, String responseHash) {
		log.info("audit.execution requestId={} agentId={} toolId={} projectId={} event=SUCCEEDED httpStatus={}", ctx.requestId(), ctx.agentId(), ctx.toolId(), ctx.projectId(), httpStatus);

		AuditEventEntity e = AuditWriteService.base(
				ctx.requestId(), ctx.projectId(), ctx.actorType(), ctx.agentId(), ctx.toolId(), AuditEventType.EXECUTION_SUCCESS.name());
		e.setHttpStatus(httpStatus);
		e.setMetadata(Map.of(
				"component", "gateway",
				"requestHash", requestHash,
				"responseHash", responseHash
		));
		auditWriteService.tryAppend(e);
	}

	public void auditExecutionFailed(ExecutionContext ctx, String errorCategory, String requestHash) {
		log.info("audit.execution requestId={} agentId={} toolId={} projectId={} event=FAILED errorCategory={}", ctx.requestId(), ctx.agentId(), ctx.toolId(), ctx.projectId(), errorCategory);

		AuditEventEntity e = AuditWriteService.base(
				ctx.requestId(), ctx.projectId(), ctx.actorType(), ctx.agentId(), ctx.toolId(), AuditEventType.EXECUTION_FAILURE.name());
		e.setMetadata(Map.of(
				"component", "gateway",
				"errorCategory", errorCategory,
				"requestHash", requestHash
		));
		auditWriteService.tryAppend(e);
	}
}
