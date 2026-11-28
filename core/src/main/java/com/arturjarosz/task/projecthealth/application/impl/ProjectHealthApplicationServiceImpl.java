package com.arturjarosz.task.projecthealth.application.impl;

import com.arturjarosz.task.dto.ProjectHealthDto;
import com.arturjarosz.task.project.application.ProjectValidator;
import com.arturjarosz.task.projecthealth.application.ProjectHealthApplicationService;
import com.arturjarosz.task.projecthealth.application.ProjectHealthSettingsApplicationService;
import com.arturjarosz.task.projecthealth.application.mapper.ProjectHealthMapper;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthEvaluator;
import com.arturjarosz.task.projecthealth.query.ProjectHealthQueryService;
import com.arturjarosz.task.sharedkernel.annotations.ApplicationService;
import com.arturjarosz.task.sharedkernel.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@ApplicationService
public class ProjectHealthApplicationServiceImpl implements ProjectHealthApplicationService {

    private final Clock clock;
    private final ProjectHealthEvaluator projectHealthEvaluator;
    private final ProjectHealthMapper projectHealthMapper;
    private final ProjectHealthQueryService projectHealthQueryService;
    private final ProjectHealthSettingsApplicationService projectHealthSettingsApplicationService;
    private final ProjectValidator projectValidator;

    @Transactional(readOnly = true)
    @Override
    public List<ProjectHealthDto> getProjectsHealth() {
        LOG.info("Getting health of projects.");

        var today = LocalDate.now(this.clock);
        var preferences = this.projectHealthSettingsApplicationService.getPreferences();
        return this.projectHealthQueryService.getProjectSnapshots(today).stream()
                .map(project -> this.projectHealthEvaluator.evaluate(project, today, preferences))
                .map(this.projectHealthMapper::mapToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public ProjectHealthDto getProjectHealth(Long projectId) {
        LOG.info("Getting health of project with id {}.", projectId);

        this.projectValidator.validateProjectExistence(projectId);
        var today = LocalDate.now(this.clock);
        var preferences = this.projectHealthSettingsApplicationService.getPreferences();
        return this.projectHealthQueryService.findProjectSnapshot(projectId, today)
                .map(project -> this.projectHealthEvaluator.evaluate(project, today, preferences))
                .map(this.projectHealthMapper::mapToDto)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @Transactional(readOnly = true)
    @Override
    public Map<Long, ProjectHealthDto> getHealthOfProjects(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) {
            return Map.of();
        }
        var today = LocalDate.now(this.clock);
        var preferences = this.projectHealthSettingsApplicationService.getPreferences();
        return this.projectHealthQueryService.getProjectSnapshots(projectIds, today).stream()
                .map(project -> this.projectHealthEvaluator.evaluate(project, today, preferences))
                .map(this.projectHealthMapper::mapToDto)
                .collect(Collectors.toMap(ProjectHealthDto::getProjectId, Function.identity()));
    }
}
