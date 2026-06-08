package com.thrAIce.mvp.gateway.observability;

import com.thrAIce.mvp.gateway.domain.ExecutionContext;
import com.thrAIce.mvp.gateway.domain.GatewayErrorCode;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Lightweight gateway metrics for Phase 3.5.
 *
 * IDs only (strict): tags use agentId/toolId/orgId (no names) to avoid ambiguity.
 */
@Component
public class GatewayMetrics {

	private final MeterRegistry registry;

	public GatewayMetrics(MeterRegistry registry) {
		this.registry = registry;
	}

	public Timer.Sample startTimer() {
		return Timer.start(registry);
	}

	public void recordAuthorization(ExecutionContext ctx, String decision, String reason) {
		Counter.builder("thraice.gateway.authorization.total")
				.tag("agentId", String.valueOf(ctx.agentId()))
				.tag("toolId", String.valueOf(ctx.toolId()))
				.tag("projectId", ctx.projectId() == null ? "null" : String.valueOf(ctx.projectId()))
				.tag("decision", decision)
				.tag("reason", reason)
				.register(registry)
				.increment();
	}

	public void recordExecutionOutcome(ExecutionContext ctx, String outcome, GatewayErrorCode errorCodeOrNull) {
		Counter.Builder b = Counter.builder("thraice.gateway.execution.total")
				.tag("agentId", String.valueOf(ctx.agentId()))
				.tag("toolId", String.valueOf(ctx.toolId()))
				.tag("projectId", ctx.projectId() == null ? "null" : String.valueOf(ctx.projectId()))
				.tag("outcome", outcome);
		if (errorCodeOrNull != null) {
			b.tag("errorCode", errorCodeOrNull.name());
		} else {
			b.tag("errorCode", "null");
		}
		b.register(registry).increment();
	}

	public void recordToolLatency(ExecutionContext ctx, Timer.Sample sample, String outcome) {
		Timer timer = Timer.builder("thraice.gateway.tool.latency")
				.tag("agentId", String.valueOf(ctx.agentId()))
				.tag("toolId", String.valueOf(ctx.toolId()))
				.tag("projectId", ctx.projectId() == null ? "null" : String.valueOf(ctx.projectId()))
				.tag("outcome", outcome)
				.publishPercentileHistogram()
				.sla(Duration.ofMillis(100), Duration.ofMillis(500), Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofSeconds(30))
				.register(registry);
		sample.stop(timer);
	}
}
