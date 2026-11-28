package com.arturjarosz.task.projecthealth.infrastructure.repository;

import com.arturjarosz.task.projecthealth.model.ProjectHealthSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectHealthSettingRepository extends JpaRepository<ProjectHealthSetting, Long> {
}
