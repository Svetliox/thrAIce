package com.thrAIce.mvp.policies.application;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PolicyConditionEvaluator {

	private static final Pattern CLAUSE_PATTERN = Pattern.compile("^([a-zA-Z][a-zA-Z0-9_.]*)\\s*==\\s*\"([^\"]*)\"$");
	private static final Pattern AND_SPLIT_PATTERN = Pattern.compile("(?i)\\s+AND\\s+");

	public void validate(String conditionExpression) {
		parse(conditionExpression);
	}

	public PolicyConditionEvaluation evaluate(String conditionExpression, PolicyEvaluationContext context) {
		List<ConditionClause> clauses = parse(conditionExpression);
		if (clauses.isEmpty()) {
			return new PolicyConditionEvaluation(true, List.of(), "No condition expression configured.");
		}
		List<PolicyConditionClauseResult> results = new ArrayList<>(clauses.size());
		boolean matched = true;
		for (ConditionClause clause : clauses) {
			String actual = resolveValue(clause.field(), context);
			boolean clauseMatched = Objects.equals(actual, clause.expected());
			matched &= clauseMatched;
			results.add(new PolicyConditionClauseResult(clause.field(), clause.expected(), actual, clauseMatched));
		}
		String explanation = matched
				? "Condition expression matched all " + results.size() + " clause(s)."
				: buildMismatchExplanation(results);
		return new PolicyConditionEvaluation(matched, List.copyOf(results), explanation);
	}

	private List<ConditionClause> parse(String conditionExpression) {
		if (conditionExpression == null || conditionExpression.isBlank()) {
			return List.of();
		}
		String normalized = conditionExpression.trim();
		String[] rawClauses = AND_SPLIT_PATTERN.split(normalized);
		List<ConditionClause> clauses = new ArrayList<>(rawClauses.length);
		for (String rawClause : rawClauses) {
			String clause = rawClause.trim();
			if (clause.isEmpty()) {
				throw new IllegalArgumentException("Condition expression contains an empty clause");
			}
			Matcher matcher = CLAUSE_PATTERN.matcher(clause);
			if (!matcher.matches()) {
				throw new IllegalArgumentException("Unsupported condition clause: " + clause);
			}
			String field = matcher.group(1);
			assertSupportedField(field);
			clauses.add(new ConditionClause(field, matcher.group(2)));
		}
		return List.copyOf(clauses);
	}

	private void assertSupportedField(String field) {
		switch (field) {
			case "agent.id", "tool.id", "project.id", "organization.id", "environment" -> {
			}
			default -> throw new IllegalArgumentException("Unsupported condition field: " + field);
		}
	}

	private String resolveValue(String field, PolicyEvaluationContext context) {
		return switch (field) {
			case "agent.id" -> context.agentId() != null ? context.agentId().toString() : null;
			case "tool.id" -> context.toolId() != null ? context.toolId().toString() : null;
			case "project.id", "organization.id" -> context.projectId() != null ? context.projectId().toString() : null;
			default -> throw new IllegalArgumentException("Unsupported condition field: " + field);
		};
	}

	private String buildMismatchExplanation(List<PolicyConditionClauseResult> results) {
		return results.stream()
				.filter(r -> !r.matched())
				.map(r -> r.field() + " expected \"" + r.expected() + "\" but was \"" + (r.actual() == null ? "<null>" : r.actual()) + "\"")
				.findFirst()
				.orElse("Condition expression did not match the request context.");
	}

	private record ConditionClause(String field, String expected) {
	}

	public record PolicyConditionEvaluation(
			boolean matched,
			List<PolicyConditionClauseResult> clauses,
			String explanation
	) {
	}

	public record PolicyConditionClauseResult(
			String field,
			String expected,
			String actual,
			boolean matched
	) {
	}
}

