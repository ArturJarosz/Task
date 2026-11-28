package com.arturjarosz.task.projecthealth.query;

import com.arturjarosz.task.projecthealth.domain.ProjectSnapshot;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProjectHealthQueryService {

    /**
     * Load what the health checks need about every project, with work logged up to given day. The number of queries
     * does not depend on the number of projects.
     */
    List<ProjectSnapshot> getProjectSnapshots(LocalDate today);

    /**
     * Like {@link #getProjectSnapshots(LocalDate)}, for the given projects only.
     */
    List<ProjectSnapshot> getProjectSnapshots(Collection<Long> projectIds, LocalDate today);

    Optional<ProjectSnapshot> findProjectSnapshot(long projectId, LocalDate today);
}
