package com.arturjarosz.task.projecthealth.model;

import lombok.Getter;

/**
 * Checks of a project's health, in the order they are shown, with the limit in days each one starts with.
 */
@Getter
public enum ProjectHealthCheckType {
    CONTRACT_SIGNED(ProjectHealthArea.CONTRACT),
    CONTRACT_DEADLINE(ProjectHealthArea.CONTRACT, 14, 0),
    STAGE_DEADLINES(ProjectHealthArea.STAGES, 7, 0),
    STAGE_DEADLINES_SET(ProjectHealthArea.STAGES),
    STAGES_WITHIN_CONTRACT(ProjectHealthArea.STAGES),
    INSTALLMENTS_ON_TIME(ProjectHealthArea.PAYMENTS),
    INSTALLMENT_DUE_DATES_SET(ProjectHealthArea.PAYMENTS),
    STAGE_INSTALLMENTS_SET(ProjectHealthArea.PAYMENTS),
    INSTALLMENTS_MATCH_CONTRACT(ProjectHealthArea.PAYMENTS),
    FINISHED_STAGES_PAID(ProjectHealthArea.PAYMENTS),
    RECENT_WORK(ProjectHealthArea.ACTIVITY, 14, 1);

    public static final int MAX_DAYS = 90;

    private final ProjectHealthArea area;
    // Empty for a check without a limit
    private final Integer defaultDays;
    private final int minDays;

    ProjectHealthCheckType(ProjectHealthArea area) {
        this(area, null, 0);
    }

    ProjectHealthCheckType(ProjectHealthArea area, Integer defaultDays, int minDays) {
        this.area = area;
        this.defaultDays = defaultDays;
        this.minDays = minDays;
    }

    public boolean hasDays() {
        return this.defaultDays != null;
    }
}
