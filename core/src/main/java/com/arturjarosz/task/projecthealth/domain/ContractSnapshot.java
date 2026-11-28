package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.contract.status.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractSnapshot(long id, ContractStatus status, LocalDate deadline, BigDecimal value) {

    public boolean isOpen() {
        return ContractStatus.OPEN_STATUSES.contains(this.status);
    }
}
