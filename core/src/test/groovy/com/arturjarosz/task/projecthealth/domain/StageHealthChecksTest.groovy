package com.arturjarosz.task.projecthealth.domain

import com.arturjarosz.task.contract.status.ContractStatus
import com.arturjarosz.task.project.status.project.ProjectStatus
import com.arturjarosz.task.project.status.stage.StageStatus
import com.arturjarosz.task.projecthealth.domain.check.StageDeadlinesCheck
import com.arturjarosz.task.projecthealth.domain.check.StageDeadlinesSetCheck
import com.arturjarosz.task.projecthealth.domain.check.StagesWithinContractCheck
import spock.lang.Specification

import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.TODAY
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.contract
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.project
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.stage

class StageHealthChecksTest extends Specification {

    def "Late and upcoming stages should fail, with the late stages first"() {
        given:
            def upcoming = stage(id: 1L, deadline: TODAY.plusDays(3))
            def late = stage(id: 2L, deadline: TODAY.minusDays(9))
            def later = stage(id: 3L, deadline: TODAY.plusDays(8))
            def veryLate = stage(id: 4L, status: StageStatus.TO_DO, deadline: TODAY.minusDays(75))
        when:
            def outcome = new StageDeadlinesCheck()
                    .evaluate(project(stages: [upcoming, late, later, veryLate]), TODAY, 7).get()
        then:
            outcome.result() == ProjectHealthResult.FAILED
            outcome.items()*.itemId() == [4L, 2L, 1L]
            outcome.items()*.result() == [ProjectHealthResult.FAILED, ProjectHealthResult.FAILED,
                                          ProjectHealthResult.WARNING]
            outcome.items().first().name() == "Concept"
            outcome.items().first().date() == TODAY.minusDays(75)
    }

    def "Stages that are only upcoming should warn"() {
        expect:
            new StageDeadlinesCheck().evaluate(project(stages: [stage(deadline: TODAY.plusDays(7))]), TODAY, 7)
                    .get().result() == ProjectHealthResult.WARNING
    }

    def "Deadline of #status stage should not be checked"() {
        given:
            def snapshot = project(contract: contract(deadline: TODAY.minusDays(30)),
                    stages: [stage(status: status, deadline: TODAY.minusDays(1))])
        expect:
            new StageDeadlinesCheck().evaluate(snapshot, TODAY, 7).isEmpty()
            new StagesWithinContractCheck().evaluate(snapshot, TODAY, null).isEmpty()
            new StageDeadlinesSetCheck().evaluate(snapshot, TODAY, null).isEmpty()
        where:
            status << [StageStatus.DONE, StageStatus.REJECTED]
    }

    def "Open stage without a deadline should warn"() {
        when:
            def outcome = new StageDeadlinesSetCheck().evaluate(
                    project(stages: [stage(id: 1L), stage(id: 2L, deadline: TODAY.plusDays(30))]), TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items()*.itemId() == [1L]
    }

    def "Stages that all have a deadline should pass"() {
        expect:
            new StageDeadlinesSetCheck().evaluate(project(stages: [stage(deadline: TODAY)]), TODAY, null).get()
                    .result() == ProjectHealthResult.PASSED
    }

    def "Project in progress without stages should warn"() {
        when:
            def outcome = new StageDeadlinesSetCheck().evaluate(project(), TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items().isEmpty()
    }

    def "Project to do without stages should not be checked"() {
        expect:
            new StageDeadlinesSetCheck().evaluate(project(status: ProjectStatus.TO_DO), TODAY, null).isEmpty()
    }

    def "Stages ending after the contract deadline should warn"() {
        when:
            def outcome = new StagesWithinContractCheck().evaluate(project(contract: contract(deadline: TODAY),
                    stages: [stage(id: 1L, deadline: TODAY), stage(id: 2L, deadline: TODAY.plusDays(1)),
                             stage(id: 3L)]), TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items()*.itemId() == [2L]
    }

    def "Stages should not be compared with a contract that #description"() {
        expect:
            new StagesWithinContractCheck().evaluate(project(contract: contractSnapshot,
                    stages: [stage(deadline: TODAY)]), TODAY, null).isEmpty()
        where:
            description       | contractSnapshot
            "has no deadline" | contract()
            "is not open"     | contract(status: ContractStatus.TERMINATED, deadline: TODAY.minusDays(1))
    }
}
