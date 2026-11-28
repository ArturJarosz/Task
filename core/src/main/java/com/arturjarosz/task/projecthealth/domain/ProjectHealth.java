package com.arturjarosz.task.projecthealth.domain;

import java.util.List;

public record ProjectHealth(long projectId, List<HealthCheckOutcome> checks) {

    public ProjectHealthLevel level() {
        if (this.checks.isEmpty()) {
            return ProjectHealthLevel.NOT_CHECKED;
        }
        if (this.hasCheckWith(ProjectHealthResult.FAILED)) {
            return ProjectHealthLevel.PROBLEMS;
        }
        return this.hasCheckWith(ProjectHealthResult.WARNING) ? ProjectHealthLevel.WARNINGS
                : ProjectHealthLevel.NO_ISSUES;
    }

    private boolean hasCheckWith(ProjectHealthResult result) {
        return this.checks.stream().anyMatch(check -> check.result() == result);
    }
}
