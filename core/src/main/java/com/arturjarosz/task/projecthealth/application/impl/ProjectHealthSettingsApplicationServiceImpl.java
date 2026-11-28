package com.arturjarosz.task.projecthealth.application.impl;

import com.arturjarosz.task.dto.ProjectHealthSettingDto;
import com.arturjarosz.task.projecthealth.application.ProjectHealthSettingsApplicationService;
import com.arturjarosz.task.projecthealth.application.mapper.ProjectHealthMapper;
import com.arturjarosz.task.projecthealth.domain.HealthCheckPreference;
import com.arturjarosz.task.projecthealth.infrastructure.repository.ProjectHealthSettingRepository;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import com.arturjarosz.task.projecthealth.model.ProjectHealthSetting;
import com.arturjarosz.task.sharedkernel.annotations.ApplicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.arturjarosz.task.projecthealth.application.ProjectHealthValidator.validateProjectHealthSettingDtos;

@Slf4j
@RequiredArgsConstructor
@ApplicationService
public class ProjectHealthSettingsApplicationServiceImpl implements ProjectHealthSettingsApplicationService {

    private final ProjectHealthMapper projectHealthMapper;
    private final ProjectHealthSettingRepository projectHealthSettingRepository;

    @Transactional(readOnly = true)
    @Override
    public List<ProjectHealthSettingDto> getProjectHealthSettings() {
        LOG.info("Getting project health settings.");

        return this.toDtos(this.getPreferences());
    }

    @Transactional
    @Override
    public List<ProjectHealthSettingDto> updateProjectHealthSettings(List<ProjectHealthSettingDto> settingDtos) {
        LOG.info("Updating project health settings.");

        validateProjectHealthSettingDtos(settingDtos);
        var saved = this.loadSettings();
        settingDtos.forEach(settingDto -> this.updateSetting(settingDto,
                saved.get(ProjectHealthCheckType.valueOf(settingDto.getType().name()))));

        LOG.info("Project health settings updated.");
        return this.toDtos(this.getPreferences());
    }

    @Transactional(readOnly = true)
    @Override
    public Map<ProjectHealthCheckType, HealthCheckPreference> getPreferences() {
        var saved = this.loadSettings();
        var preferences = new EnumMap<ProjectHealthCheckType, HealthCheckPreference>(ProjectHealthCheckType.class);
        for (var type : ProjectHealthCheckType.values()) {
            var setting = saved.get(type);
            preferences.put(type, setting != null ? setting.toPreference() : HealthCheckPreference.defaultOf(type));
        }
        return preferences;
    }

    private void updateSetting(ProjectHealthSettingDto settingDto, ProjectHealthSetting setting) {
        var type = ProjectHealthCheckType.valueOf(settingDto.getType().name());
        var preference = new HealthCheckPreference(settingDto.getEnabled(), settingDto.getDays());
        if (setting != null) {
            setting.update(preference);
        } else if (!preference.equals(HealthCheckPreference.defaultOf(type))) {
            this.projectHealthSettingRepository.save(new ProjectHealthSetting(type, preference));
        }
    }

    private Map<ProjectHealthCheckType, ProjectHealthSetting> loadSettings() {
        return this.projectHealthSettingRepository.findAll().stream()
                .collect(Collectors.toMap(ProjectHealthSetting::getType, Function.identity()));
    }

    private List<ProjectHealthSettingDto> toDtos(Map<ProjectHealthCheckType, HealthCheckPreference> preferences) {
        return preferences.entrySet().stream()
                .map(entry -> this.projectHealthMapper.mapToSettingDto(entry.getKey(), entry.getValue()))
                .toList();
    }
}
