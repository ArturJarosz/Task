package com.arturjarosz.task.projecthealth.application

import com.arturjarosz.task.dto.ProjectHealthCheckTypeDto
import com.arturjarosz.task.dto.ProjectHealthSettingDto
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType
import com.arturjarosz.task.sharedkernel.exceptions.IllegalArgumentException
import spock.lang.Specification

class ProjectHealthValidatorTest extends Specification {

    def "Default settings should be valid"() {
        when:
            ProjectHealthValidator.validateProjectHealthSettingDtos(defaultSettings())
        then:
            noExceptionThrown()
    }

    def "#days days for #type should be valid: #valid"() {
        given:
            def settings = defaultSettings()
            settings.find { it.type == type }.days = days
        when:
            def thrown = null
            try {
                ProjectHealthValidator.validateProjectHealthSettingDtos(settings)
            } catch (IllegalArgumentException e) {
                thrown = e
            }
        then:
            (thrown == null) == valid
        where:
            type                                        | days || valid
            ProjectHealthCheckTypeDto.CONTRACT_DEADLINE | 0    || true
            ProjectHealthCheckTypeDto.CONTRACT_DEADLINE | 90   || true
            ProjectHealthCheckTypeDto.CONTRACT_DEADLINE | 91   || false
            ProjectHealthCheckTypeDto.CONTRACT_DEADLINE | -1   || false
            ProjectHealthCheckTypeDto.CONTRACT_DEADLINE | null || false
            ProjectHealthCheckTypeDto.RECENT_WORK       | 1    || true
            ProjectHealthCheckTypeDto.RECENT_WORK       | 0    || false
            ProjectHealthCheckTypeDto.CONTRACT_SIGNED   | 5    || false
    }

    def "Settings that are #description should not be valid"() {
        when:
            ProjectHealthValidator.validateProjectHealthSettingDtos(settings)
        then:
            thrown(IllegalArgumentException)
        where:
            description              | settings
            "missing"                | null
            "missing a check"        | defaultSettings().drop(1)
            "given twice"            | defaultSettings() + defaultSettings().take(1)
            "missing a type"         | defaultSettings().drop(1) + new ProjectHealthSettingDto(enabled: true)
            "missing on or off"      | defaultSettings().drop(1) +
                    new ProjectHealthSettingDto(type: ProjectHealthCheckTypeDto.CONTRACT_SIGNED)
    }

    private static List<ProjectHealthSettingDto> defaultSettings() {
        return ProjectHealthCheckType.values().collect {
            new ProjectHealthSettingDto(type: ProjectHealthCheckTypeDto.valueOf(it.name()), enabled: true,
                    days: it.defaultDays)
        }
    }
}
