package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;

/**
 * Whether a health check is run and its limit in days, which is empty for a check without one.
 */
public record HealthCheckPreference(boolean enabled, Integer days) {

    public static HealthCheckPreference defaultOf(ProjectHealthCheckType type) {
        return new HealthCheckPreference(true, type.getDefaultDays());
    }
}
