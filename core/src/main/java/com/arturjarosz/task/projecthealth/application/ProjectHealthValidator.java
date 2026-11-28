package com.arturjarosz.task.projecthealth.application;

import com.arturjarosz.task.dto.ProjectHealthSettingDto;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthExceptionCodes;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import com.arturjarosz.task.sharedkernel.exceptions.ExceptionCodes;

import java.util.EnumSet;
import java.util.List;

import static com.arturjarosz.task.sharedkernel.exceptions.BaseValidator.assertIsTrue;
import static com.arturjarosz.task.sharedkernel.exceptions.BaseValidator.assertNotNull;
import static com.arturjarosz.task.sharedkernel.exceptions.BaseValidator.createMessageCode;

public final class ProjectHealthValidator {

    public static void validateProjectHealthSettingDtos(List<ProjectHealthSettingDto> settingDtos) {
        assertNotNull(settingDtos, createMessageCode(ExceptionCodes.NULL,
                ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING));
        var types = EnumSet.noneOf(ProjectHealthCheckType.class);
        for (var settingDto : settingDtos) {
            validateProjectHealthSettingDto(settingDto);
            assertIsTrue(types.add(ProjectHealthCheckType.valueOf(settingDto.getType().name())), typeNotValidCode());
        }
        assertIsTrue(types.size() == ProjectHealthCheckType.values().length, typeNotValidCode());
    }

    private static void validateProjectHealthSettingDto(ProjectHealthSettingDto settingDto) {
        assertNotNull(settingDto.getType(), createMessageCode(ExceptionCodes.NULL,
                ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING, ProjectHealthExceptionCodes.TYPE));
        assertNotNull(settingDto.getEnabled(), createMessageCode(ExceptionCodes.NULL,
                ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING, ProjectHealthExceptionCodes.ENABLED));
        var type = ProjectHealthCheckType.valueOf(settingDto.getType().name());
        var days = settingDto.getDays();
        if (!type.hasDays()) {
            assertIsTrue(days == null, createMessageCode(ExceptionCodes.NOT_VALID,
                    ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING, ProjectHealthExceptionCodes.LIMIT));
            return;
        }
        assertNotNull(days, createMessageCode(ExceptionCodes.NULL, ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING,
                ProjectHealthExceptionCodes.DAYS));
        assertIsTrue(days >= type.getMinDays() && days <= ProjectHealthCheckType.MAX_DAYS,
                createMessageCode(ExceptionCodes.NOT_VALID, ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING,
                        ProjectHealthExceptionCodes.DAYS), type.getMinDays(), ProjectHealthCheckType.MAX_DAYS);
    }

    private static String typeNotValidCode() {
        return createMessageCode(ExceptionCodes.NOT_VALID, ProjectHealthExceptionCodes.PROJECT_HEALTH_SETTING,
                ProjectHealthExceptionCodes.TYPE);
    }

    private ProjectHealthValidator() {
        throw new IllegalStateException(ExceptionCodes.NOT_FOR_INSTANTIATING);
    }
}
