package com.arturjarosz.task.projecthealth.domain.check;

import com.arturjarosz.task.projecthealth.domain.HealthCheck;
import com.arturjarosz.task.projecthealth.domain.HealthCheckOutcome;
import com.arturjarosz.task.projecthealth.domain.HealthItem;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthItemType;
import com.arturjarosz.task.projecthealth.domain.ProjectHealthResult;
import com.arturjarosz.task.projecthealth.domain.ProjectSnapshot;
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
public class RecentWorkCheck implements HealthCheck {

    @Override
    public ProjectHealthCheckType getType() {
        return ProjectHealthCheckType.RECENT_WORK;
    }

    @Override
    public Optional<HealthCheckOutcome> evaluate(ProjectSnapshot project, LocalDate today, Integer days) {
        if (!project.isInProgress()) {
            return Optional.empty();
        }
        if (project.lastWorkDate() != null) {
            return Optional.of(this.outcome(ProjectHealthItemType.LAST_WORK, project.lastWorkDate(), today, days));
        }
        // A project that has just started has had no time to be worked on
        return Optional.ofNullable(project.startDate())
                .map(startDate -> this.outcome(ProjectHealthItemType.PROJECT_START, startDate, today, days));
    }

    private HealthCheckOutcome outcome(ProjectHealthItemType itemType, LocalDate since, LocalDate today, int days) {
        var result = since.isBefore(today.minusDays(days)) ? ProjectHealthResult.WARNING : ProjectHealthResult.PASSED;
        return HealthCheckOutcome.of(this.getType(), List.of(HealthItem.ofDate(itemType, since, result)));
    }
}
