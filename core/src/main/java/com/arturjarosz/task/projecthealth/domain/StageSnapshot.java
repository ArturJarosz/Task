package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.project.status.stage.StageStatus;

import java.time.LocalDate;

public record StageSnapshot(long id, String name, StageStatus status, LocalDate deadline) {

    public boolean isOpen() {
        return StageStatus.OPEN_STATUSES.contains(this.status);
    }

    public boolean isRejected() {
        return this.status == StageStatus.REJECTED;
    }

    public boolean isDone() {
        return this.status == StageStatus.DONE;
    }
}
