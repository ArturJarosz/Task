package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.project.status.project.ProjectStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * What the health checks need to know about a project. The last work date is the day of its last time entry or
 * supervision visit, future ones left out, and empty when there is none.
 */
public record ProjectSnapshot(long id, ProjectStatus status, LocalDate startDate, ContractSnapshot contract,
                              List<StageSnapshot> stages, List<InstallmentSnapshot> installments,
                              LocalDate lastWorkDate) {

    private static final Set<ProjectStatus> OPEN_STATUSES = Set.of(ProjectStatus.TO_DO, ProjectStatus.IN_PROGRESS);

    public boolean isOpen() {
        return OPEN_STATUSES.contains(this.status);
    }

    public boolean isInProgress() {
        return this.status == ProjectStatus.IN_PROGRESS;
    }

    public List<StageSnapshot> openStages() {
        return this.stages.stream().filter(StageSnapshot::isOpen).toList();
    }

    public List<StageSnapshot> openStagesWithDeadline() {
        return this.stages.stream().filter(stage -> stage.isOpen() && stage.deadline() != null).toList();
    }

    public List<InstallmentSnapshot> unpaidInstallments() {
        return this.installments.stream().filter(installment -> !installment.paid()).toList();
    }
}
