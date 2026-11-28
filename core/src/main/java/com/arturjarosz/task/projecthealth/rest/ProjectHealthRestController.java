package com.arturjarosz.task.projecthealth.rest;

import com.arturjarosz.task.dto.ProjectHealthDto;
import com.arturjarosz.task.dto.ProjectHealthSettingDto;
import com.arturjarosz.task.projecthealth.application.ProjectHealthApplicationService;
import com.arturjarosz.task.projecthealth.application.ProjectHealthSettingsApplicationService;
import com.arturjarosz.task.rest.ProjectHealthApi;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
public class ProjectHealthRestController implements ProjectHealthApi {

    @NonNull
    private final ProjectHealthApplicationService projectHealthApplicationService;
    @NonNull
    private final ProjectHealthSettingsApplicationService projectHealthSettingsApplicationService;

    @Override
    public ResponseEntity<List<ProjectHealthDto>> getProjectsHealth() {
        return new ResponseEntity<>(this.projectHealthApplicationService.getProjectsHealth(), HttpStatus.OK);
    }

    @Override
    public ResponseEntity<ProjectHealthDto> getProjectHealth(Long projectId) {
        return new ResponseEntity<>(this.projectHealthApplicationService.getProjectHealth(projectId), HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<ProjectHealthSettingDto>> getProjectHealthSettings() {
        return new ResponseEntity<>(this.projectHealthSettingsApplicationService.getProjectHealthSettings(),
                HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<ProjectHealthSettingDto>> updateProjectHealthSettings(
            List<ProjectHealthSettingDto> projectHealthSettingDtos) {
        return new ResponseEntity<>(
                this.projectHealthSettingsApplicationService.updateProjectHealthSettings(projectHealthSettingDtos),
                HttpStatus.OK);
    }
}
