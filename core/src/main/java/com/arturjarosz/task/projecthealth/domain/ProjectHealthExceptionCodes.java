package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.sharedkernel.exceptions.ExceptionCodes;

public final class ProjectHealthExceptionCodes {
    public static final String DAYS = "days";
    public static final String ENABLED = "enabled";
    public static final String LIMIT = "limit";
    public static final String PROJECT_HEALTH_SETTING = "projectHealthSetting";
    public static final String TYPE = "type";

    private ProjectHealthExceptionCodes() {
        throw new IllegalStateException(ExceptionCodes.NOT_FOR_INSTANTIATING);
    }
}
