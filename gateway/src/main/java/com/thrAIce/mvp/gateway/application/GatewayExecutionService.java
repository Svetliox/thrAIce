package com.thrAIce.mvp.gateway.application;

import com.thrAIce.mvp.auth.observability.RequestContext;
import com.thrAIce.mvp.auth.security.AgentAuthentication;
import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.common.domain.BadRequestException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteRequest;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteResponse;
import com.thrAIce.mvp.gateway.domain.ExecutionContext;
import com.thrAIce.mvp.gateway.domain.GatewayErrorCode;
import com.thrAIce.mvp.gateway.domain.GatewayException;
import com.thrAIce.mvp.gateway.observability.GatewayMetrics;
import com.thrAIce.mvp.gateway.tool.ToolExecutionRouter;
import com.thrAIce.mvp.policies.application.PolicyEvaluationResult;
import com.thrAIce.mvp.policies.application.PolicyEvaluationService;
import com.thrAIce.mvp.policies.domain.PolicyDecision;
import com.thrAIce.mvp.tools.application.ToolInputSchemaValidator;
import com.thrAIce.mvp.tools.domain.ToolStatus;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolEntity;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolRepository;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GatewayExecutionService {

	private final ToolRepository toolRepository;
	private final PolicyEvaluationService policyEvaluationService;
	private final ToolExecutionRouter toolExecutionRouter;
	private final GatewayAuditService gatewayAuditService;
	private final GatewayMetrics gatewayMetrics;
	private final GatewayRequestContractService gatewayRequestContractService;

	public GatewayExecuteResponse execute(GatewayExecuteRequest request) {
		OffsetDateTime startedAt = OffsetDateTime.now();
		UUID requestId = RequestContext.requireRequestId(
				org.springframework.web.context.request.RequestContextHolder.currentRequestAttributes()
						.getAttribute(RequestContext.ATTR_REQUEST_ID, org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST)
		);

		AgentAuthentication auth = requireAgentAuth();
		UUID agentId = auth.getAgentId();
		String actorType = "SERVICE_ACCOUNT"; // Default for now
		UUID projectId = resolveProjectId();
		GatewayExecuteRequest normalizedRequest = gatewayRequestContractService.validateAndNormalize(request);

		ToolEntity tool = resolveTool(projectId, normalizedRequest);
		if (tool.getStatus() != ToolStatus.ACTIVE) {
			throw new GatewayException(GatewayErrorCode.TOOL_DISABLED, 403, "Tool is disabled");
		}
		normalizedRequest = normalizeExecutionOptions(normalizedRequest, tool);
		ToolInputSchemaValidator.validateInput(normalizedRequest.input(), tool.getInputSchemaJson());
		String requestHash = gatewayRequestContractService.hashRequest(normalizedRequest);

		ExecutionContext ctx = new ExecutionContext(requestId, agentId, actorType, tool.getId(), projectId, startedAt);

		// ⭐ Use JWT-based policy evaluation with role names from token
		PolicyEvaluationResult decision = policyEvaluationService.evaluateFromJwtClaims(
				projectId,
				agentId,
				tool.getId(),
				auth.getRoles() // Roles from JWT claims (no DB lookup!)
		);

		gatewayAuditService.auditAuthorization(ctx, decision, requestHash);
		gatewayMetrics.recordAuthorization(ctx, decision.decision().name(), decision.reason().name());
		if (decision.decision() != PolicyDecision.ALLOW) {
			gatewayMetrics.recordExecutionOutcome(ctx, "POLICY_DENIED", GatewayErrorCode.POLICY_DENIED);
			throw new GatewayException(GatewayErrorCode.POLICY_DENIED, 403, "Policy denied: " + decision.reason());
		}

		gatewayAuditService.auditExecutionStarted(ctx, requestHash);
		Timer.Sample sample = gatewayMetrics.startTimer();
		GatewayExecuteResponse.ToolResponse toolResponse;
		String responseHash;
		try {
			toolResponse = toolExecutionRouter.executeHttpTool(ctx, tool, normalizedRequest);
			responseHash = gatewayRequestContractService.hashToolResponse(toolResponse);
			gatewayAuditService.auditExecutionSucceeded(ctx, toolResponse.status(), requestHash, responseHash);
			gatewayMetrics.recordExecutionOutcome(ctx, "SUCCEEDED", null);
			gatewayMetrics.recordToolLatency(ctx, sample, "SUCCEEDED");
		} catch (GatewayException ex) {
			gatewayAuditService.auditExecutionFailed(ctx, ex.getCode().name(), requestHash);
			gatewayMetrics.recordExecutionOutcome(ctx, "FAILED", ex.getCode());
			gatewayMetrics.recordToolLatency(ctx, sample, "FAILED");
			throw ex;
		} catch (Exception ex) {
			gatewayAuditService.auditExecutionFailed(ctx, "UNEXPECTED_ERROR", requestHash);
			gatewayMetrics.recordExecutionOutcome(ctx, "FAILED", GatewayErrorCode.TOOL_EXECUTION_FAILED);
			gatewayMetrics.recordToolLatency(ctx, sample, "FAILED");
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool execution failed", ex);
		}

		OffsetDateTime finishedAt = OffsetDateTime.now();
		long durationMs = java.time.Duration.between(startedAt, finishedAt).toMillis();
		return new GatewayExecuteResponse(
				ctx.requestId(),
				ctx.agentId(),
				ctx.toolId(),
				ctx.projectId(),
				"ALLOW",
				decision.reason().name(),
				requestHash,
				responseHash,
				startedAt,
				finishedAt,
				durationMs,
				toolResponse
		);
	}

	private AgentAuthentication requireAgentAuth() {
		var a = SecurityContextHolder.getContext().getAuthentication();
		if (a instanceof AgentAuthentication aa) {
			return aa;
		}
		throw new GatewayException(GatewayErrorCode.UNAUTHENTICATED, 401, "Unauthenticated");
	}

	private ToolEntity resolveTool(UUID projectId, GatewayExecuteRequest request) {
		boolean hasId = request.toolId() != null;
		boolean hasName = request.toolName() != null && !request.toolName().isBlank();
		if (hasId == hasName) {
			throw new BadRequestException("Exactly one of toolId or toolName must be provided");
		}
		if (hasId) {
			return toolRepository.findByProjectIdAndId(projectId, request.toolId())
					.orElseThrow(() -> new NotFoundException("Tool not found: " + request.toolId()));
		}
		return toolRepository.findByProjectIdAndName(projectId, request.toolName())
				.orElseThrow(() -> new NotFoundException("Tool not found: " + request.toolName()));
	}

	private UUID resolveProjectId() {
		RequestAttributes attrs = RequestContextHolder.currentRequestAttributes();
		if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
			throw new BadRequestException("Project context unavailable");
		}
		return ProjectContext.requireProjectId(servletAttrs.getRequest(), false);
	}

	private GatewayExecuteRequest normalizeExecutionOptions(GatewayExecuteRequest request, ToolEntity tool) {
		Integer toolTimeout = tool.getTimeoutMs();
		if (toolTimeout == null || toolTimeout <= 0) {
			return request;
		}
		var opts = request.options();
		if (opts != null && opts.timeoutMs() != null) {
			return request; // request override wins
		}
		var newOpts = new GatewayExecuteRequest.GatewayExecutionOptions(toolTimeout,
				opts != null ? opts.allowBinaryResponseBase64() : null);
		return new GatewayExecuteRequest(request.toolId(), request.toolName(), request.input(), newOpts);
	}
}
