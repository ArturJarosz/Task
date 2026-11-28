package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * What a health check found on a project: passed without items, or the worst result of its items, failed ones first
 * and then by date.
 */
public record HealthCheckOutcome(ProjectHealthCheckType type, ProjectHealthResult result, List<HealthItem> items) {

    private static final Comparator<HealthItem> WORST_FIRST = Comparator.comparing(HealthItem::result)
            .thenComparing(HealthItem::date, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder()))
            .thenComparing(HealthItem::itemId, Comparator.nullsLast(Comparator.<Long>naturalOrder()));

    /**
     * The worst result of given items, passed ones left out.
     */
    public static HealthCheckOutcome of(ProjectHealthCheckType type, List<HealthItem> items) {
        var issues = items.stream()
                .filter(item -> item.result() != ProjectHealthResult.PASSED)
                .sorted(WORST_FIRST)
                .toList();
        var result = issues.isEmpty() ? ProjectHealthResult.PASSED : issues.getFirst().result();
        return new HealthCheckOutcome(type, result, issues);
    }

    public static HealthCheckOutcome warningWithoutItems(ProjectHealthCheckType type) {
        return new HealthCheckOutcome(type, ProjectHealthResult.WARNING, List.of());
    }
}
