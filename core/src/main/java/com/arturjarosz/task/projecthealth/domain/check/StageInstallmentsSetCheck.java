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

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Every stage that is paid for should have an installment.
 */
@Component
public class StageInstallmentsSetCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.STAGE_INSTALLMENTS_SET;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        var stages = InstallmentsMatchContractCheck.paidStages(project);
        if (stages.isEmpty()) {
            return Optional.empty();
        }
        var stageIdsWithInstallment = project.installments().stream()
                .map(InstallmentSnapshot::stage)
                .filter(Objects::nonNull)
                .map(StageSnapshot::id)
                .collect(Collectors.toSet());
        var items = stages.stream()
                .filter(stage -> !stageIdsWithInstallment.contains(stage.id()))
                .map(stage -> HealthItem.of(stage, ProjectHealthResult.WARNING))
                .toList();
        return Optional.of(HealthCheckOutcome.of(this.getType(), items));
    }
}
