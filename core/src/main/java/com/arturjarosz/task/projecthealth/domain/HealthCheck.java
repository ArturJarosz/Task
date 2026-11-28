package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;

import java.time.LocalDate;
import java.util.Optional;

public interface HealthCheck {

    ProjectHealthCheckType getType();

    /**
     * Checks the project, or returns empty when it has nothing this check looks at. The days are empty for a check
     * without a limit.
     */
    Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days);
}
