package com.arturjarosz.task.projecthealth.domain;

public enum ProjectHealthItemType {
    CONTRACT, STAGE, INSTALLMENT,
    // only give a date: the last day work was logged, or the day the project started when there was none
    LAST_WORK, PROJECT_START
}
