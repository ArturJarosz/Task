package com.arturjarosz.task.projecthealth.domain.check;

import com.arturjarosz.task.projecthealth.domain.HealthCheck;
import com.arturjarosz.task.projecthealth.domain.HealthCheckOutcome;
import com.arturjarosz.task.projecthealth.domain.HealthItem;
import com.arturjarosz.task.projecthealth.domain.InstallmentSnapshot;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthResult;
import com.arturjarosz.task.projecthealth.domain.ProjectSnapshot;
import com.arturjarosz.task.projecthealth.domain.StageSnapshot;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Together with the deposit, the installments should add up to the contract value. Whether every stage has one is
 * {@link StageInstallmentsSetCheck}.
 */
@Component
public class InstallmentsMatchContractCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.INSTALLMENTS_MATCH_CONTRACT;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        if (paidStages(project).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(HealthCheckOutcome.of(this.getType(), wrongTotal(project).stream().toList()));
    }

    /**
     * The stages installments are planned for: none while the contract isn't open, and never a rejected stage, as it
     * is not paid for. Both installment checks look at a project only when it has some.
     */
    static List<StageSnapshot> paidStages(ProjectSnapshot project) {
        if (!project.contract().isOpen()) {
            return List.of();
        }
        return project.stages().stream().filter(stage -> !stage.isRejected()).toList();
    }

    private static Optional<HealthItem> wrongTotal(ProjectSnapshot project) {
        var contract = project.contract();
        var total = project.installments().stream()
                .map(InstallmentSnapshot::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // compareTo, as equal amounts can have a different scale; a contract without a value has nothing to compare
        if (contract.value() == null || total.compareTo(contract.value()) == 0) {
            return Optional.empty();
        }
        return Optional.of(HealthItem.ofInstallmentsTotal(contract, total, ProjectHealthResult.WARNING));
    }
}
