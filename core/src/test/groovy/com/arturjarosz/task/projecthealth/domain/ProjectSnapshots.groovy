package com.arturjarosz.task.projecthealth.domain

import com.arturjarosz.task.contract.status.ContractStatus
import com.arturjarosz.task.project.status.project.ProjectStatus
import com.arturjarosz.task.project.status.stage.StageStatus

import java.time.LocalDate

/**
 * Snapshots for the tests of the health checks: a project in progress on a signed contract, with nothing else unless
 * given.
 */
class ProjectSnapshots {
    static final LocalDate TODAY = LocalDate.of(2026, 11, 24)

    static ProjectSnapshot project(Map<String, ?> args = [:]) {
        return new ProjectSnapshot(1L, args.status ?: ProjectStatus.IN_PROGRESS, args.startDate, args.contract ?: contract(),
                args.stages ?: [], args.installments ?: [], args.lastWorkDate)
    }

    static ContractSnapshot contract(Map<String, ?> args = [:]) {
        return new ContractSnapshot(10L, args.status ?: ContractStatus.SIGNED, args.deadline, args.value)
    }

    static StageSnapshot stage(Map<String, ?> args = [:]) {
        return new StageSnapshot(args.id ?: 20L, args.name ?: "Concept", args.status ?: StageStatus.IN_PROGRESS,
                args.deadline)
    }

    static InstallmentSnapshot installment(Map<String, ?> args = [:]) {
        return new InstallmentSnapshot(args.id ?: 30L, args.stage, args.paid ?: false, args.dueDate,
                args.amount ?: 1000.00)
    }
}
