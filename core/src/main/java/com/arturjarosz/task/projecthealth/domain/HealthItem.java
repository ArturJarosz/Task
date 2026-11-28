package com.arturjarosz.task.projecthealth.domain;

import com.arturjarosz.task.contract.status.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Something a health check warns about or fails because of. Holds only the facts; the frontend makes the text.
 */
public record HealthItem(ProjectHealthItemType itemType, Long itemId, Long stageId, String name, LocalDate date,
                         BigDecimal amount, BigDecimal expectedAmount, ContractStatus contractStatus,
                         ProjectHealthResult result) {

    public static HealthItem of(ContractSnapshot contract, ProjectHealthResult result) {
        return new HealthItem(ProjectHealthItemType.CONTRACT, contract.id(), null, null, contract.deadline(), null,
                null, contract.status(), result);
    }

    public static HealthItem of(StageSnapshot stage, ProjectHealthResult result) {
        return new HealthItem(ProjectHealthItemType.STAGE, stage.id(), stage.id(), stage.name(), stage.deadline(),
                null, null, null, result);
    }

    public static HealthItem of(InstallmentSnapshot installment, ProjectHealthResult result) {
        var stage = installment.stage();
        return new HealthItem(ProjectHealthItemType.INSTALLMENT, installment.id(), stage != null ? stage.id() : null,
                stage != null ? stage.name() : null, installment.dueDate(), installment.amount(), null, null,
                result);
    }

    /**
     * Installments that add up to given amount instead of the contract value.
     */
    public static HealthItem ofInstallmentsTotal(ContractSnapshot contract, BigDecimal total,
            ProjectHealthResult result) {
        return new HealthItem(ProjectHealthItemType.CONTRACT, contract.id(), null, null, null, total, contract.value(),
                contract.status(), result);
    }

    public static HealthItem ofDate(ProjectHealthItemType itemType, LocalDate date, ProjectHealthResult result) {
        return new HealthItem(itemType, null, null, null, date, null, null, null, result);
    }
}
