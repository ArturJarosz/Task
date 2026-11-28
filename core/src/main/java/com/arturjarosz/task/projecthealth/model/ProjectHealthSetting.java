package com.arturjarosz.task.projecthealth.model;

import com.arturjarosz.task.projecthealth.domain.HealthCheckPreference;
import com.arturjarosz.task.sharedkernel.model.AbstractAggregateRoot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;

import java.io.Serial;

/**
 * A health check that has been changed, for all users; checks without one use the defaults of
 * {@link ProjectHealthCheckType}.
 */
@SuppressWarnings("java:S2160") // equality is tested on uuid value, no need to override with same code
@Entity
@SequenceGenerator(name = "sequence_generator", sequenceName = "project_health_setting_sequence", allocationSize = 1)
@Table(name = "PROJECT_HEALTH_SETTING")
public class ProjectHealthSetting extends AbstractAggregateRoot {
    @Serial
    private static final long serialVersionUID = 2716057334958103627L;

    @Getter
    @Enumerated(EnumType.STRING)
    @Column(name = "TYPE", nullable = false, updatable = false)
    private ProjectHealthCheckType type;

    @Column(name = "ENABLED", nullable = false)
    private boolean enabled;

    // Empty for a check without a limit
    @Column(name = "DAYS")
    private Integer days;

    protected ProjectHealthSetting() {
        // needed by JPA
    }

    public ProjectHealthSetting(ProjectHealthCheckType type, HealthCheckPreference preference) {
        this.type = type;
        this.update(preference);
    }

    public void update(HealthCheckPreference preference) {
        this.enabled = preference.enabled();
        this.days = preference.days();
    }

    public HealthCheckPreference toPreference() {
        return new HealthCheckPreference(this.enabled, this.days);
    }
}
