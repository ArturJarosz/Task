package com.arturjarosz.task.projecthealth.domain

import com.arturjarosz.task.project.status.project.ProjectStatus
import com.arturjarosz.task.projecthealth.domain.check.RecentWorkCheck
import spock.lang.Specification

import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.TODAY
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.project

class RecentWorkCheckTest extends Specification {

    def check = new RecentWorkCheck()

    def "Last work on #lastWorkDate and a start on #startDate should give #result"() {
        when:
            def outcome = check.evaluate(project(lastWorkDate: lastWorkDate, startDate: startDate), TODAY, 14).get()
        then:
            outcome.result() == result
            outcome.items()*.itemType() == (itemType ? [itemType] : [])
        where:
            lastWorkDate        | startDate           || result                      | itemType
            TODAY               | null                || ProjectHealthResult.PASSED  | null
            TODAY.minusDays(14) | null                || ProjectHealthResult.PASSED  | null
            TODAY.minusDays(15) | null                || ProjectHealthResult.WARNING | ProjectHealthItemType.LAST_WORK
            TODAY.minusDays(15) | TODAY.minusDays(1)  || ProjectHealthResult.WARNING | ProjectHealthItemType.LAST_WORK
            null                | TODAY.minusDays(3)  || ProjectHealthResult.PASSED  | null
            null                | TODAY.minusDays(15) || ProjectHealthResult.WARNING | ProjectHealthItemType.PROJECT_START
    }

    def "Project without work and a start date should not be checked"() {
        expect:
            check.evaluate(project(), TODAY, 14).isEmpty()
    }

    def "Project in #status should not be checked"() {
        expect:
            check.evaluate(project(status: status, lastWorkDate: TODAY.minusDays(100)), TODAY, 14).isEmpty()
        where:
            status << [ProjectStatus.TO_DO, ProjectStatus.DONE]
    }
}
