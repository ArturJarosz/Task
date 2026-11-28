package com.arturjarosz.task.projecthealth.query.impl;

import com.arturjarosz.task.contract.model.QContract;
import com.arturjarosz.task.finance.model.QFinancialData;
import com.arturjarosz.task.finance.model.QInstallment;
import com.arturjarosz.task.finance.model.QProjectFinancialData;
import com.arturjarosz.task.project.model.QProject;
import com.arturjarosz.task.project.model.QStage;
import com.arturjarosz.task.project.model.QTask;
import com.arturjarosz.task.project.model.QTimeEntry;
import com.arturjarosz.task.projecthealth.domain.ContractSnapshot;
import com.arturjarosz.task.projecthealth.domain.InstallmentSnapshot;
import com.arturjarosz.task.projecthealth.domain.ProjectSnapshot;
import com.arturjarosz.task.projecthealth.domain.StageSnapshot;
import com.arturjarosz.task.projecthealth.query.ProjectHealthQueryService;
import com.arturjarosz.task.sharedkernel.annotations.Finder;
import com.arturjarosz.task.sharedkernel.infrastructure.AbstractQueryService;
import com.arturjarosz.task.supervision.model.QSupervision;
import com.arturjarosz.task.supervision.model.QSupervisionVisit;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberPath;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reads only the columns the checks need, as loading the entities would load their stages, tasks and financial data
 * project by project.
 */
@Finder
public class ProjectHealthQueryServiceImpl extends AbstractQueryService<QProject> implements ProjectHealthQueryService {

    private static final QContract CONTRACT = QContract.contract;
    private static final QFinancialData FINANCIAL_DATA = QFinancialData.financialData;
    private static final QInstallment INSTALLMENT = QInstallment.installment;
    private static final QProject PROJECT = QProject.project;
    private static final QProjectFinancialData PROJECT_FINANCIAL_DATA = QProjectFinancialData.projectFinancialData;
    private static final QStage STAGE = QStage.stage;
    private static final QSupervision SUPERVISION = QSupervision.supervision;
    private static final QSupervisionVisit SUPERVISION_VISIT = QSupervisionVisit.supervisionVisit;
    private static final QTask TASK = QTask.task;
    private static final QTimeEntry TIME_ENTRY = QTimeEntry.timeEntry;

    public ProjectHealthQueryServiceImpl() {
        super(PROJECT);
    }

    @Override
    public List<ProjectSnapshot> getProjectSnapshots(LocalDate today) {
        return this.loadSnapshots(null, today);
    }

    @Override
    public List<ProjectSnapshot> getProjectSnapshots(Collection<Long> projectIds, LocalDate today) {
        return projectIds.isEmpty() ? List.of() : this.loadSnapshots(projectIds, today);
    }

    @Override
    public Optional<ProjectSnapshot> findProjectSnapshot(long projectId, LocalDate today) {
        return this.loadSnapshots(List.of(projectId), today).stream().findFirst();
    }

    // All projects when the ids are empty
    private List<ProjectSnapshot> loadSnapshots(Collection<Long> projectIds, LocalDate today) {
        var stages = this.loadStages(projectIds);
        var installments = this.loadInstallments(projectIds, stages);
        var lastTimeEntryDates = this.loadLastTimeEntryDates(projectIds, today);
        var lastVisitDates = this.loadLastVisitDates(projectIds, today);
        return this.query()
                .select(PROJECT.id, PROJECT.status, PROJECT.startDate, CONTRACT.id, CONTRACT.status, CONTRACT.deadline,
                        CONTRACT.offerValue.value)
                .from(PROJECT)
                .join(CONTRACT).on(CONTRACT.id.eq(PROJECT.contractId))
                .where(isProject(PROJECT.id, projectIds))
                .orderBy(PROJECT.id.asc())
                .fetch().stream()
                .map(row -> {
                    var id = row.get(PROJECT.id);
                    return new ProjectSnapshot(id, row.get(PROJECT.status), row.get(PROJECT.startDate),
                            new ContractSnapshot(row.get(CONTRACT.id), row.get(CONTRACT.status),
                                    row.get(CONTRACT.deadline), row.get(CONTRACT.offerValue.value)),
                            List.copyOf(stages.getOrDefault(id, Map.of()).values()),
                            installments.getOrDefault(id, List.of()),
                            latest(lastTimeEntryDates.get(id), lastVisitDates.get(id)));
                })
                .toList();
    }

    private Map<Long, Map<Long, StageSnapshot>> loadStages(Collection<Long> projectIds) {
        return this.query()
                .select(PROJECT.id, STAGE.id, STAGE.name, STAGE.status, STAGE.deadline)
                .from(PROJECT)
                .join(PROJECT.stages, STAGE)
                .where(isProject(PROJECT.id, projectIds))
                .fetch().stream()
                .collect(Collectors.groupingBy(row -> row.get(PROJECT.id), Collectors.mapping(
                        row -> new StageSnapshot(row.get(STAGE.id), row.get(STAGE.name), row.get(STAGE.status),
                                row.get(STAGE.deadline)),
                        Collectors.toMap(StageSnapshot::id, Function.identity()))));
    }

    private Map<Long, List<InstallmentSnapshot>> loadInstallments(Collection<Long> projectIds,
            Map<Long, Map<Long, StageSnapshot>> stages) {
        return this.query()
                .select(PROJECT_FINANCIAL_DATA.projectId, INSTALLMENT.id, INSTALLMENT.stageId, INSTALLMENT.dueDate,
                        FINANCIAL_DATA.paid, FINANCIAL_DATA.value.value)
                .from(PROJECT_FINANCIAL_DATA)
                .join(PROJECT_FINANCIAL_DATA.installments, INSTALLMENT)
                .join(INSTALLMENT.financialData, FINANCIAL_DATA)
                .where(isProject(PROJECT_FINANCIAL_DATA.projectId, projectIds))
                .fetch().stream()
                .collect(Collectors.groupingBy(row -> row.get(PROJECT_FINANCIAL_DATA.projectId), Collectors.mapping(
                        row -> toInstallment(row, stages.getOrDefault(row.get(PROJECT_FINANCIAL_DATA.projectId),
                                Map.of())),
                        Collectors.toList())));
    }

    private Map<Long, LocalDate> loadLastTimeEntryDates(Collection<Long> projectIds, LocalDate today) {
        return this.query()
                .select(PROJECT.id, TIME_ENTRY.workDate.max())
                .from(PROJECT)
                .join(PROJECT.stages, STAGE)
                .join(STAGE.tasks, TASK)
                .join(TIME_ENTRY).on(TIME_ENTRY.taskId.eq(TASK.id))
                .where(isProject(PROJECT.id, projectIds), TIME_ENTRY.workDate.loe(today))
                .groupBy(PROJECT.id)
                .fetch().stream()
                .collect(Collectors.toMap(row -> row.get(PROJECT.id), row -> row.get(TIME_ENTRY.workDate.max())));
    }

    private Map<Long, LocalDate> loadLastVisitDates(Collection<Long> projectIds, LocalDate today) {
        return this.query()
                .select(SUPERVISION.projectId, SUPERVISION_VISIT.dateOfVisit.max())
                .from(SUPERVISION)
                .join(SUPERVISION.supervisionVisits, SUPERVISION_VISIT)
                .where(isProject(SUPERVISION.projectId, projectIds), SUPERVISION_VISIT.dateOfVisit.loe(today))
                .groupBy(SUPERVISION.projectId)
                .fetch().stream()
                .collect(Collectors.toMap(row -> row.get(SUPERVISION.projectId),
                        row -> row.get(SUPERVISION_VISIT.dateOfVisit.max())));
    }

    private static InstallmentSnapshot toInstallment(Tuple row, Map<Long, StageSnapshot> projectStages) {
        var stageId = row.get(INSTALLMENT.stageId);
        return new InstallmentSnapshot(row.get(INSTALLMENT.id), stageId != null ? projectStages.get(stageId) : null,
                Boolean.TRUE.equals(row.get(FINANCIAL_DATA.paid)), row.get(INSTALLMENT.dueDate),
                row.get(FINANCIAL_DATA.value.value));
    }

    // QueryDSL leaves out an empty condition
    private static BooleanExpression isProject(NumberPath<Long> projectIdPath, Collection<Long> projectIds) {
        return projectIds != null ? projectIdPath.in(projectIds) : null;
    }

    private static LocalDate latest(LocalDate first, LocalDate second) {
        if (first == null || second == null) {
            return first != null ? first : second;
        }
        return first.isAfter(second) ? first : second;
    }
}
