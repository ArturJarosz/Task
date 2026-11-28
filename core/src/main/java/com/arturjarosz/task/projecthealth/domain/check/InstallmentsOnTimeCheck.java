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
public class InstallmentsOnTimeCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.INSTALLMENTS_ON_TIME;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        if (project.installments().isEmpty()) {
            return Optional.empty();
        }
        var items = project.unpaidInstallments().stream()
                .filter(installment -> installment.dueDate() != null && installment.dueDate().isBefore(today))
                .map(installment -> HealthItem.of(installment, ProjectHealthResult.FAILED))
                .toList();
        return Optional.of(HealthCheckOutcome.of(this.getType(), items));
    }
}
