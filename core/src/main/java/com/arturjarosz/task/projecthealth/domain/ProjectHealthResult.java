package com.arturjarosz.task.projecthealth.domain;

import java.time.LocalDate;

/**
 * Result of a health check or of one of its items, the worst first.
 */
public enum ProjectHealthResult {
    FAILED, WARNING, PASSED;

    /**
     * A passed deadline fails, and one that is today or at most the given number of days away warns.
     */
    public static ProjectHealthResult ofDeadline(LocalDate deadline, LocalDate today, int warningDays) {
        if (deadline.isBefore(today)) {
            return FAILED;
        }
        return deadline.isAfter(today.plusDays(warningDays)) ? PASSED : WARNING;
    }
}
