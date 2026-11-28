package com.arturjarosz.task.projecthealth.application;

import com.arturjarosz.task.dto.ProjectHealthSettingDto;
import com.arturjarosz.task.projecthealth.domain.HealthCheckPreference;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;

import java.util.List;
import java.util.Map;

public interface ProjectHealthSettingsApplicationService {

    /**
     * Settings of every health check, with the default for the ones that have not been changed.
     */
    List<ProjectHealthSettingDto> getProjectHealthSettings();

    /**
     * Saves the settings of every health check, shared by all users.
     */
    List<ProjectHealthSettingDto> updateProjectHealthSettings(List<ProjectHealthSettingDto> settingDtos);

    Map<ProjectHealthCheckType, HealthCheckPreference> getPreferences();
}
