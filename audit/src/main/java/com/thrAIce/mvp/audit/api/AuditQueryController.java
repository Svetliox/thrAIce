package com.thrAIce.mvp.audit.api;

import com.thrAIce.mvp.audit.api.dto.AuditEventResponse;
import com.thrAIce.mvp.audit.application.AuditEventSpecs;
import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventEntity;
import com.thrAIce.mvp.audit.infrastructure.persistence.AuditEventRepository;
import com.thrAIce.mvp.common.api.PageResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping({"/api/v1/audit", "/api/v1/projects/{projectId}/audit"})
@RequiredArgsConstructor
public class AuditQueryController {
	private static final Duration DEFAULT_RANGE = Duration.ofHours(24);
	private static final Duration MAX_RANGE = Duration.ofDays(7);

	private final AuditEventRepository repo;

	/**
	 * Query audit events.
	 *
	 * Filters (all optional) are applied in the database:
	 * - agentId
	 * - toolId
	 * - eventType
	 * - requestId
	 * - status (MVP: maps to decision=ALLOW|DENY)
	 * - time range (from/to)
	 *
	 * Safety:
	 * - time range is mandatory but defaulted (last 24h)
	 * - max query window bounded to 7 days
	 */
	@GetMapping("/events")
	public PageResponse<AuditEventResponse> queryEvents(
			HttpServletRequest servletRequest,
			@RequestParam(required = false) UUID agentId,
			@RequestParam(required = false) UUID toolId,
			@RequestParam(required = false) String eventType,
			@RequestParam(required = false) UUID requestId,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size,
			@RequestParam(defaultValue = "desc") String sort
	) {
		OffsetDateTime now = OffsetDateTime.now();
		OffsetDateTime fromN = from != null ? from : now.minus(DEFAULT_RANGE);
		OffsetDateTime toN = to != null ? to : now;
		if (fromN.isAfter(toN)) {
			throw new IllegalArgumentException("from must be <= to");
		}
		Duration window = Duration.between(fromN, toN);
		if (window.compareTo(MAX_RANGE) > 0) {
			throw new IllegalArgumentException("time range too large (max " + MAX_RANGE.toDays() + " days)");
		}

		if (size < 1) size = 1;
		if (size > 200) size = 200;

		Sort.Direction dir = "asc".equalsIgnoreCase(sort) ? Sort.Direction.ASC : Sort.Direction.DESC;
		var pageable = PageRequest.of(page, size, Sort.by(dir, "timestamp"));
		UUID projectId = ProjectContext.requireProjectId(servletRequest, true);

		Specification<AuditEventEntity> spec = Specification.where(AuditEventSpecs.projectId(projectId)).and(AuditEventSpecs.tsBetween(fromN, toN));
		if (agentId != null) spec = spec.and(AuditEventSpecs.agentId(agentId));
		if (toolId != null) spec = spec.and(AuditEventSpecs.toolId(toolId));
		if (requestId != null) spec = spec.and(AuditEventSpecs.requestId(requestId));
		if (eventType != null && !eventType.isBlank()) spec = spec.and(AuditEventSpecs.eventType(eventType.trim().toUpperCase()));

		// MVP status: decision field
		if (status != null && !status.isBlank()) {
			String s = status.trim().toUpperCase();
			if (!s.equals("ALLOW") && !s.equals("DENY")) {
				throw new IllegalArgumentException("status must be ALLOW or DENY");
			}
			spec = spec.and(AuditEventSpecs.decision(s));
		}

		Page<AuditEventResponse> pageRes = repo.findAll(spec, pageable).map(this::toDto);
		return new PageResponse<>(pageRes.getContent(), pageRes.getTotalElements(), pageRes.getTotalPages(), pageRes.getSize(), pageRes.getNumber());
	}

	@GetMapping("/requests/{requestId}/trace")
	public List<AuditEventResponse> getRequestTrace(@PathVariable UUID requestId, HttpServletRequest servletRequest) {
		UUID projectId = ProjectContext.requireProjectId(servletRequest, true);
		return repo.findAllByProjectIdAndRequestIdOrderByTimestampAsc(projectId, requestId).stream().map(this::toDto).toList();
	}

	private AuditEventResponse toDto(AuditEventEntity e) {
		Map<String, Object> md = e.getMetadata() != null ? e.getMetadata() : Map.of();
		return new AuditEventResponse(
			e.getEventId(),
			e.getTimestamp(),
			e.getEventType(),
			e.getProjectId(),
			e.getActorType(),
			e.getActorId(),
			e.getToolId(),
			e.getRequestId(),
			e.getDecision(),
			e.getReasonCode(),
			e.getLatencyMs(),
			e.getHttpStatus(),
			md
		);
	}
}
