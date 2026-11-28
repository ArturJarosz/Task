package com.arturjarosz.task.projecthealth.domain.check;

import com.arturjarosz.task.contract.status.ContractStatus;
import com.arturjarosz.task.projecthealth.domain.HealthCheck;
import com.arturjarosz.task.projecthealth.domain.HealthCheckOutcome;
import com.arturjarosz.task.projecthealth.domain.HealthItem;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthResult;
import com.arturjarosz.task.projecthealth.domain.ProjectSnapshot;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
public class ContractSignedCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.CONTRACT_SIGNED;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        var contract = project.contract();
        var result = resultOf(contract.status(), project.isInProgress());
        return Optional.of(HealthCheckOutcome.of(this.getType(), List.of(HealthItem.of(contract, result))));
    }

    // Work may start on an accepted contract, and a rejected contract can go back to an offer while work goes on
    private static ProjectHealthResult resultOf(ContractStatus status, boolean workInProgress) {
        return switch (status) {
            case OFFER, ACCEPTED -> workInProgress ? ProjectHealthResult.WARNING : ProjectHealthResult.PASSED;
            case REJECTED, TERMINATED -> ProjectHealthResult.FAILED;
            case SIGNED, COMPLETED -> ProjectHealthResult.PASSED;
        };
    }
}
