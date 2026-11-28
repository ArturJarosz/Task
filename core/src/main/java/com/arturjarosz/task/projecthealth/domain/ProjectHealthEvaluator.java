package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.projecthealth.model.ProjectHealthArea;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import com.arturjarosz.task.sharedkernel.annotations.DomainService;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@DomainService
public class ProjectHealthEvaluator {

    private final List<HealthCheck> healthChecks;

    public ProjectHealthEvaluator(List<HealthCheck> healthChecks) {
        this.healthChecks = healthChecks.stream().sorted(Comparator.comparing(HealthCheck::getType)).toList();
    }

    /**
     * Runs the checks that are on and that the project gets.
     */
    public ProjectHealth evaluate(ProjectSnapshot project, LocalDate today,
            Map<ProjectHealthCheckType, HealthCheckPreference> preferences) {
        var outcomes = this.healthChecks.stream()
                .filter(check -> preferences.get(check.getType()).enabled())
                .filter(check -> getsChecksOf(project, check.getType().getArea()))
                .map(check -> check.evaluate(project, today, preferences.get(check.getType()).days()))
                .flatMap(Optional::stream)
                .toList();
        return new ProjectHealth(project.id(), outcomes);
    }

    // Work on a finished or rejected project is over, though its unpaid installments are still due
    private static boolean getsChecksOf(ProjectSnapshot project, ProjectHealthArea area) {
        return project.isOpen() || area == ProjectHealthArea.PAYMENTS && !project.unpaidInstallments().isEmpty();
    }
}
