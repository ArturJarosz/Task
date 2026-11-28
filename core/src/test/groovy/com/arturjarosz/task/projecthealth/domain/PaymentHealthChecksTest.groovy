package com.arturjarosz.task.projecthealth.domain

import com.arturjarosz.task.contract.status.ContractStatus
import com.arturjarosz.task.project.status.stage.StageStatus
import com.arturjarosz.task.projecthealth.domain.check.FinishedStagesPaidCheck
import com.arturjarosz.task.projecthealth.domain.check.InstallmentDueDatesSetCheck
import com.arturjarosz.task.projecthealth.domain.check.InstallmentsMatchContractCheck
import com.arturjarosz.task.projecthealth.domain.check.InstallmentsOnTimeCheck
import com.arturjarosz.task.projecthealth.domain.check.StageInstallmentsSetCheck
import spock.lang.Specification

import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.TODAY
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.contract
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.installment
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.project
import static com.arturjarosz.task.projecthealth.domain.ProjectSnapshots.stage

class PaymentHealthChecksTest extends Specification {

    def "Installment due #dueDate, paid: #paid, should give #result"() {
        expect:
            new InstallmentsOnTimeCheck().evaluate(project(installments: [installment(dueDate: dueDate, paid: paid)]),
                    TODAY, null).get().result() == result
        where:
            dueDate            | paid  || result
            TODAY.minusDays(1) | false || ProjectHealthResult.FAILED
            TODAY              | false || ProjectHealthResult.PASSED
            null               | false || ProjectHealthResult.PASSED
            TODAY.minusDays(1) | true  || ProjectHealthResult.PASSED
    }

    def "Overdue installment should come with its stage, due date and amount"() {
        when:
            def item = new InstallmentsOnTimeCheck().evaluate(project(installments: [
                    installment(stage: stage(id: 5L), dueDate: TODAY.minusDays(1))]), TODAY, null).get().items().first()
        then:
            item.itemType() == ProjectHealthItemType.INSTALLMENT
            item.itemId() == 30L
            item.stageId() == 5L
            item.name() == "Concept"
            item.date() == TODAY.minusDays(1)
            item.amount() == 1000.00
    }

    def "Overdue deposit should come without a stage"() {
        when:
            def item = new InstallmentsOnTimeCheck().evaluate(project(installments: [
                    installment(dueDate: TODAY.minusDays(1))]), TODAY, null).get().items().first()
        then:
            item.stageId() == null
            item.name() == null
    }

    def "Only unpaid installments without a due date should warn"() {
        when:
            def outcome = new InstallmentDueDatesSetCheck().evaluate(project(installments: [
                    installment(id: 1L), installment(id: 2L, paid: true), installment(id: 3L, dueDate: TODAY)]), TODAY,
                    null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items()*.itemId() == [1L]
    }

    def "Only unpaid installments of done stages should warn"() {
        given:
            def done = stage(id: 1L, status: StageStatus.DONE)
        when:
            def outcome = new FinishedStagesPaidCheck().evaluate(project(installments: [
                    installment(id: 1L, stage: done), installment(id: 2L, stage: done, paid: true),
                    installment(id: 3L, stage: stage(id: 2L)), installment(id: 4L)]), TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items()*.itemId() == [1L]
    }

    def "Done stages that are paid should pass"() {
        expect:
            new FinishedStagesPaidCheck().evaluate(project(installments: [
                    installment(stage: stage(status: StageStatus.DONE), paid: true)]), TODAY, null).get().result() ==
                    ProjectHealthResult.PASSED
    }

    def "Installments of every stage that add up to the contract value with the deposit should pass"() {
        given:
            def concept = stage(id: 1L, status: StageStatus.DONE)
            def interior = stage(id: 2L)
            def rejected = stage(id: 3L, status: StageStatus.REJECTED)
        when:
            def outcome = new InstallmentsMatchContractCheck().evaluate(project(contract: contract(value: 3500),
                    stages: [concept, interior, rejected],
                    installments: [installment(stage: concept, paid: true), installment(stage: interior, amount: 2000.00),
                                   installment(amount: 500.0)]), TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.PASSED
    }

    def "Stage without an installment should warn, whatever the total"() {
        given:
            def concept = stage(id: 1L)
        when:
            def outcome = new StageInstallmentsSetCheck().evaluate(project(contract: contract(value: 1000),
                    stages: [concept, stage(id: 2L, name: "Interior")], installments: [installment(stage: concept)]),
                    TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items()*.itemType() == [ProjectHealthItemType.STAGE]
            outcome.items()*.name() == ["Interior"]
    }

    def "Installments that add up to #total should warn with the contract value"() {
        given:
            def concept = stage(id: 1L)
        when:
            def outcome = new InstallmentsMatchContractCheck().evaluate(project(contract: contract(value: 1000),
                    stages: [concept], installments: [installment(stage: concept, amount: total)]), TODAY, null).get()
        then:
            outcome.result() == ProjectHealthResult.WARNING
            outcome.items()*.itemType() == [ProjectHealthItemType.CONTRACT]
            outcome.items()*.amount() == [total]
            outcome.items()*.expectedAmount() == [1000]
        where:
            total << [999.99, 1200.00]
    }

    def "Stages without any installment should give one warning about the stages and one about the total"() {
        given:
            def project = project(contract: contract(value: 1000), stages: [stage()])
        expect:
            new StageInstallmentsSetCheck().evaluate(project, TODAY, null).get().items()*.itemType() ==
                    [ProjectHealthItemType.STAGE]
            new InstallmentsMatchContractCheck().evaluate(project, TODAY, null).get().items()*.itemType() ==
                    [ProjectHealthItemType.CONTRACT]
    }

    def "Every stage with an installment should pass, though the total is wrong"() {
        given:
            def concept = stage(id: 1L)
        expect:
            new StageInstallmentsSetCheck().evaluate(project(contract: contract(value: 1000), stages: [concept],
                    installments: [installment(stage: concept, amount: 200)]), TODAY, null).get().result() ==
                    ProjectHealthResult.PASSED
    }

    def "Installments should not be checked when #description"() {
        expect:
            check.evaluate(project(contract: contractSnapshot, stages: stages), TODAY, null).isEmpty()
        where:
            [check, description, contractSnapshot, stages] << [
                    [new InstallmentsMatchContractCheck(), new StageInstallmentsSetCheck()],
                    [["there are no stages", contract(value: 1000), []],
                     ["every stage is rejected", contract(value: 1000), [stage(status: StageStatus.REJECTED)]],
                     ["the contract is not open", contract(value: 1000, status: ContractStatus.TERMINATED), [stage()]]]
            ].combinations().collect { check, row -> [check] + row }
    }

    def "Project without installments should get no checks of their dates and payments"() {
        expect:
            check.evaluate(project(stages: [stage(status: StageStatus.DONE)]), TODAY, null).isEmpty()
        where:
            check << [new InstallmentsOnTimeCheck(), new InstallmentDueDatesSetCheck(), new FinishedStagesPaidCheck()]
    }
}
