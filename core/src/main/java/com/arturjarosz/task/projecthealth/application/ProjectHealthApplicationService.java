package com.arturjarosz.task.projecthealth.application;

import com.arturjarosz.task.dto.ProjectHealthDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ProjectHealthApplicationService {

    /**
     * Health of every project, worked out from the current data.
     */
    List<ProjectHealthDto> getProjectsHealth();

    ProjectHealthDto getProjectHealth(Long projectId);

    /**
     * Health of the given projects by project id, for the lists that show it next to each project.
     */
    Map<Long, ProjectHealthDto> getHealthOfProjects(Collection<Long> projectIds);
}
