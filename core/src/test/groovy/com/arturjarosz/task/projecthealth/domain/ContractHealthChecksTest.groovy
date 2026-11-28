package com.arturjarosz.task.projecthealth.domain

import com.arturjarosz.task.contract.status.ContractStatus
import com.arturjarosz.task.project.status.project.ProjectStatus
import com.arturjarosz.task.projecthealth.domain.check.ContractDeadlineCheck
import com.arturjarosz.task.projecthealth.domain.check.ContractSignedCheck
import spock.lang.Specification

import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.TODAY
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.contract
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.project

class ContractHealthChecksTest extends Specification {

    def "#contractStatus contract of a project in #projectStatus should give #result"() {
        when:
            def outcome = new ContractSignedCheck()
                    .evaluate(project(status: projectStatus, contract: contract(status: contractStatus)), TODAY, null).get()
        then:
            outcome.result() == result
            outcome.items()*.contractStatus() == (result == ProjectHealthResult.PASSED ? [] : [contractStatus])
        where:
            projectStatus             | contractStatus            || result
            ProjectStatus.TO_DO       | ContractStatus.OFFER      || ProjectHealthResult.PASSED
            ProjectStatus.TO_DO       | ContractStatus.ACCEPTED   || ProjectHealthResult.PASSED
            ProjectStatus.TO_DO       | ContractStatus.SIGNED     || ProjectHealthResult.PASSED
            ProjectStatus.TO_DO       | ContractStatus.REJECTED   || ProjectHealthResult.FAILED
            ProjectStatus.TO_DO       | ContractStatus.TERMINATED || ProjectHealthResult.FAILED
            ProjectStatus.IN_PROGRESS | ContractStatus.OFFER      || ProjectHealthResult.WARNING
            ProjectStatus.IN_PROGRESS | ContractStatus.ACCEPTED   || ProjectHealthResult.WARNING
            ProjectStatus.IN_PROGRESS | ContractStatus.SIGNED     || ProjectHealthResult.PASSED
            ProjectStatus.IN_PROGRESS | ContractStatus.COMPLETED  || ProjectHealthResult.PASSED
            ProjectStatus.IN_PROGRESS | ContractStatus.REJECTED   || ProjectHealthResult.FAILED
            ProjectStatus.IN_PROGRESS | ContractStatus.TERMINATED || ProjectHealthResult.FAILED
    }

    def "Contract deadline #daysAway days away with a limit of #limit days should give #result"() {
        when:
            def outcome = new ContractDeadlineCheck()
                    .evaluate(project(contract: contract(deadline: TODAY.plusDays(daysAway))), TODAY, limit).get()
        then:
            outcome.result() == result
        where:
            daysAway | limit || result
            15       | 14    || ProjectHealthResult.PASSED
            14       | 14    || ProjectHealthResult.WARNING
            0        | 14    || ProjectHealthResult.WARNING
            -1       | 14    || ProjectHealthResult.FAILED
            1        | 0     || ProjectHealthResult.PASSED
            0        | 0     || ProjectHealthResult.WARNING
    }

    def "Deadline of #status contract should not be checked"() {
        expect:
            new ContractDeadlineCheck().evaluate(
                    project(contract: contract(status: status, deadline: TODAY.minusDays(1))), TODAY, 14).isEmpty()
        where:
            status << [ContractStatus.REJECTED, ContractStatus.TERMINATED, ContractStatus.COMPLETED]
    }

    def "Contract without a deadline should not be checked"() {
        expect:
            new ContractDeadlineCheck().evaluate(project(), TODAY, 14).isEmpty()
    }
}
