package com.arturjarosz.task.projecthealth.domain.check;

import com.arturjarosz.task.projecthealth.domain.HealthCheck;
import com.arturjarosz.task.projecthealth.domain.HealthCheckOutcome;
import com.arturjarosz.task.projecthealth.domain.HealthItem;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthResult;
import com.arturjarosz.task.projecthealth.domain.ProjectSnapshot;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

@Component
public class FinishedStagesPaidCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.FINISHED_STAGES_PAID;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        var installmentsOfDoneStages = project.installments().stream()
                .filter(installment -> installment.stage() != null && installment.stage().isDone())
                .toList();
        if (installmentsOfDoneStages.isEmpty()) {
            return Optional.empty();
        }
        var items = installmentsOfDoneStages.stream()
                .filter(installment -> !installment.paid())
                .map(installment -> HealthItem.of(installment, ProjectHealthResult.WARNING))
                .toList();
        return Optional.of(HealthCheckOutcome.of(this.getType(), items));
    }
}
