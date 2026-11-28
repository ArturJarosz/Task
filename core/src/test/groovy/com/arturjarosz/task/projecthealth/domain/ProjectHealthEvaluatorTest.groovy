package com.arturjarosz.task.projecthealth.domain

import com.arturjarosz.task.contract.status.ContractStatus
import com.arturjarosz.task.project.status.project.ProjectStatus
import com.arturjarosz.task.project.status.stage.StageStatus
import com.arturjarosz.task.projecthealth.domain.check.ContractDeadlineCheck
import com.arturjarosz.task.projecthealth.domain.check.ContractSignedCheck
import com.arturjarosz.task.projecthealth.domain.check.FinishedStagesPaidCheck
import com.arturjarosz.task.projecthealth.domain.check.InstallmentDueDatesSetCheck
import com.arturjarosz.task.projecthealth.domain.check.InstallmentsMatchContractCheck
import com.arturjarosz.task.projecthealth.domain.check.StageInstallmentsSetCheck
import com.arturjarosz.task.projecthealth.domain.check.InstallmentsOnTimeCheck
import com.arturjarosz.task.projecthealth.domain.check.RecentWorkCheck
import com.arturjarosz.task.projecthealth.domain.check.StageDeadlinesCheck
import com.arturjarosz.task.projecthealth.domain.check.StageDeadlinesSetCheck
import com.arturjarosz.task.projecthealth.domain.check.StagesWithinContractCheck
import com.arturjarosz.task.projecthealth.model.ProjectHealthArea
import com.arturjarosz.task.projecthealth.model.ProjectHealthCheckType
import spock.lang.Specification

import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.TODAY
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.contract
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.installment
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.project
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.stage

class ProjectHealthEvaluatorTest extends Specification {

    // Not in the order of their types
    def evaluator = new ProjectHealthEvaluator([new RecentWorkCheck(), new InstallmentsOnTimeCheck(),
                                                new FinishedStagesPaidCheck(), new InstallmentDueDatesSetCheck(),
                                                new StagesWithinContractCheck(), new StageDeadlinesSetCheck(),
                                                new StageDeadlinesCheck(), new ContractDeadlineCheck(),
                                                new ContractSignedCheck(), new InstallmentsMatchContractCheck(),
                                                new StageInstallmentsSetCheck()])

    def "Healthy project should pass every check, in the order of their types"() {
        when:
            def health = evaluator.evaluate(healthyProject(), TODAY, preferences())
        then:
            health.level() == ProjectHealthLevel.NO_ISSUES
            health.checks()*.type() == ProjectHealthCheckType.values().toList()
            health.checks().every { it.items().isEmpty() }
    }

    def "Project with warnings only should have warnings"() {
        when:
            def health = evaluator.evaluate(healthyProject(contract: contract(status: ContractStatus.ACCEPTED,
                    deadline: TODAY.plusDays(100))), TODAY, preferences())
        then:
            health.level() == ProjectHealthLevel.WARNINGS
    }

    def "Project with a failed check among warnings should have problems"() {
        when:
            def health = evaluator.evaluate(healthyProject(contract: contract(status: ContractStatus.ACCEPTED,
                    deadline: TODAY.minusDays(1))), TODAY, preferences())
        then:
            health.level() == ProjectHealthLevel.PROBLEMS
            health.checks().find { it.type() == ProjectHealthCheckType.CONTRACT_SIGNED }.result() ==
                    ProjectHealthResult.WARNING
    }

    def "Project in #status should get only the payment checks"() {
        when:
            def health = evaluator.evaluate(healthyProject(status: status,
                    contract: contract(deadline: TODAY.minusDays(1)),
                    installments: [installment(dueDate: TODAY.minusDays(1))]), TODAY, preferences())
        then:
            health.level() == ProjectHealthLevel.PROBLEMS
            health.checks()*.type()*.area.unique() == [ProjectHealthArea.PAYMENTS]
        where:
            status << [ProjectStatus.DONE, ProjectStatus.COMPLETED, ProjectStatus.REJECTED]
    }

    def "Completed project with everything paid should not be checked"() {
        when:
            def health = evaluator.evaluate(healthyProject(status: ProjectStatus.COMPLETED,
                    installments: [installment(paid: true)]), TODAY, preferences())
        then:
            health.level() == ProjectHealthLevel.NOT_CHECKED
            health.checks().isEmpty()
    }

    def "Check turned off should not be run"() {
        given:
            def preferences = preferences()
            preferences[ProjectHealthCheckType.INSTALLMENT_DUE_DATES_SET] = new HealthCheckPreference(false, null)
        when:
            def health = evaluator.evaluate(healthyProject(stages: [], installments: [installment()],
                    status: ProjectStatus.TO_DO), TODAY, preferences)
        then:
            health.level() == ProjectHealthLevel.NO_ISSUES
            !health.checks()*.type().contains(ProjectHealthCheckType.INSTALLMENT_DUE_DATES_SET)
    }

    def "Limit in days should come from the settings"() {
        given:
            def preferences = preferences()
            preferences[ProjectHealthCheckType.CONTRACT_DEADLINE] = new HealthCheckPreference(true, 30)
            def openStage = stage(deadline: TODAY.plusDays(20))
            def snapshot = healthyProject(contract: contract(deadline: TODAY.plusDays(20)), stages: [openStage],
                    installments: [installment(stage: openStage, paid: true)])
        expect:
            evaluator.evaluate(snapshot, TODAY, this.preferences()).level() == ProjectHealthLevel.NO_ISSUES
            evaluator.evaluate(snapshot, TODAY, preferences).level() == ProjectHealthLevel.WARNINGS
    }

    def "Open project should not be checked when every check is off"() {
        given:
            def allOff = preferences().collectEntries { type, preference ->
                [type, new HealthCheckPreference(false, preference.days())]
            }
        expect:
            evaluator.evaluate(healthyProject(), TODAY, allOff).level() == ProjectHealthLevel.NOT_CHECKED
    }

    private static ProjectSnapshot healthyProject(Map<String, ?> args = [:]) {
        def doneStage = stage(id: 2L, status: StageStatus.DONE)
        def openStage = stage(id: 1L, deadline: TODAY.plusDays(50))
        return project([contract: contract(deadline: TODAY.plusDays(100)), lastWorkDate: TODAY,
                        stages: [openStage, doneStage],
                        installments: [installment(stage: doneStage, paid: true),
                                       installment(stage: openStage, dueDate: TODAY.plusDays(60))]] + args)
    }

    private static Map<ProjectHealthCheckType, HealthCheckPreference> preferences() {
        return ProjectHealthCheckType.values().collectEntries { [it, HealthCheckPreference.defaultOf(it)] }
    }
}
