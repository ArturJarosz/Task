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
public class StageDeadlinesSetCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.STAGE_DEADLINES_SET;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        if (project.isInProgress() && project.stages().isEmpty()) {
            return Optional.of(HealthCheckOutcome.warningWithoutItems(this.getType()));
        }
        var stages = project.openStages();
        if (stages.isEmpty()) {
            return Optional.empty();
        }
        var items = stages.stream()
                .filter(stage -> stage.deadline() == null)
                .map(stage -> HealthItem.of(stage, ProjectHealthResult.WARNING))
                .toList();
        return Optional.of(HealthCheckOutcome.of(this.getType(), items));
    }
}
