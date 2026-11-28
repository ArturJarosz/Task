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
public class StageDeadlinesCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.STAGE_DEADLINES;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        var stages = project.openStagesWithDeadline();
        if (stages.isEmpty()) {
            return Optional.empty();
        }
        var items = stages.stream()
                .map(stage -> HealthItem.of(stage, ProjectHealthResult.ofDeadline(stage.deadline(), today, days)))
                .toList();
        return Optional.of(HealthCheckOutcome.of(this.getType(), items));
    }
}
