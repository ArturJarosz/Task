package com.arturjarosz.task.projecthealth.application.mapper;

import com.arturjarosz.task.dto.ProjectHealthCheckDto;
import com.arturjarosz.task.dto.ProjectHealthDto;
import com.arturjarosz.task.dto.ProjectHealthLevelDto;
import com.arturjarosz.task.dto.ProjectHealthSettingDto;
import com.arturjarosz.task.projecthealth.domain.HealthCheckOutcome;
import com.arturjarosz.task.projecthealth.domain.HealthCheckPreference;
import com.arturjarosz.task.projecthealth.domain.ProjectHealth;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthLevel;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ProjectHealthMapper {

    // MapStruct reads only the components of a record, and the level is worked out from the checks
    @Mapping(target = "level", expression = "java(this.mapLevel(projectHealth.level()))")
    ProjectHealthDto mapToDto(ProjectHealth projectHealth);

    @Mapping(source = "type.area", target = "area")
    ProjectHealthCheckDto mapCheckToDto(HealthCheckOutcome outcome);

    ProjectHealthLevelDto mapLevel(ProjectHealthLevel level);

    @Mapping(source = "type", target = "type")
    @Mapping(source = "type.area", target = "area")
    @Mapping(source = "preference.enabled", target = "enabled")
    @Mapping(source = "preference.days", target = "days")
    @Mapping(target = "minDays", expression = "java(type.hasDays() ? type.getMinDays() : null)")
    @Mapping(target = "maxDays", expression = "java(type.hasDays() ? ProjectHealthCheckType.MAX_DAYS : null)")
    ProjectHealthSettingDto mapToSettingDto(ProjectHealthCheckType type, HealthCheckPreference preference);
}
