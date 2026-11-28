package com.arturjarosz.task.projecthealth

import com.arturjarosz.task.configuration.BaseTestIT
import com.arturjarosz.task.configuration.ClockConfiguration
import com.arturjarosz.task.dto.ArchitectDto
import com.arturjarosz.task.dto.ClientDto
import com.arturjarosz.task.dto.ContractDto
import com.arturjarosz.task.dto.ContractStatusDto
import com.arturjarosz.task.dto.EntityProjectsSummaryDto
import com.arturjarosz.task.dto.InstallmentDto
import com.arturjarosz.task.dto.ProjectCreateDto
import com.arturjarosz.task.dto.ProjectDto
import com.arturjarosz.task.dto.ProjectHealthAreaDto
import com.arturjarosz.task.dto.ProjectHealthCheckDto
import com.arturjarosz.task.dto.ProjectHealthCheckTypeDto
import com.arturjarosz.task.dto.ProjectHealthDto
import com.arturjarosz.task.dto.ProjectHealthItemTypeDto
import com.arturjarosz.task.dto.ProjectHealthLevelDto
import com.arturjarosz.task.dto.ProjectHealthResultDto
import com.arturjarosz.task.dto.ProjectHealthSettingDto
import com.arturjarosz.task.dto.StageDto
import com.arturjarosz.task.dto.SupervisionDto
import com.arturjarosz.task.dto.SupervisionVisitDto
import com.arturjarosz.task.dto.TaskDto
import com.arturjarosz.task.dto.TaskStatusDto
import com.arturjarosz.task.dto.TimeEntryDto
import com.arturjarosz.task.utils.TestsHelper
import jakarta.persistence.EntityManager
import org.hibernate.SessionFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.ObjectMapper

import java.time.LocalDate

class ProjectHealthTestIT extends BaseTestIT {
    static final String ARCHITECTS_URI = "/architects"
    static final String CLIENTS_URI = "/clients"
    static final String CONTRACTS_URI = "/contracts"
    static final String PROJECTS_URI = "/projects"
    static final String SETTINGS_URI = "/project-health-settings"
    static final ObjectMapper MAPPER = new ObjectMapper()

    final def architectDto = this.readJson('json/architect/architect.json', ArchitectDto)
    final def clientDto = this.readJson('json/client/privateClient.json', ClientDto)
    final def projectCreateDto = this.readJson('json/project/properProject.json', ProjectCreateDto)

    @Autowired
    private MockMvc mockMvc
    @Autowired
    private EntityManager entityManager

    private final LocalDate today = LocalDate.now(ClockConfiguration.ZONE)
    private Long architectId

    // Health

    @Transactional
    def "New project with an offer should have no issues"() {
        given:
            def project = this.createProject(this.today.plusDays(100))
        when:
            def health = this.health(project.id)
        then:
            health.level == ProjectHealthLevelDto.NO_ISSUES
            health.checks*.type == [ProjectHealthCheckTypeDto.CONTRACT_SIGNED, ProjectHealthCheckTypeDto.CONTRACT_DEADLINE]
            health.checks*.area.unique() == [ProjectHealthAreaDto.CONTRACT]
            health.checks.every { it.result == ProjectHealthResultDto.PASSED && it.items.empty }
    }

    @Transactional
    def "Work on an accepted contract should give a warning"() {
        given:
            def project = this.createProject(this.today.plusDays(100))
            this.startWork(project, this.createStage(project.id, this.today.plusDays(50), null).id)
        when:
            def health = this.health(project.id)
        then:
            health.level == ProjectHealthLevelDto.WARNINGS
            def check = this.check(health, ProjectHealthCheckTypeDto.CONTRACT_SIGNED)
            check.result == ProjectHealthResultDto.WARNING
            check.items*.itemType == [ProjectHealthItemTypeDto.CONTRACT]
            check.items*.itemId == [project.contract.id]
            check.items*.contractStatus == [ContractStatusDto.ACCEPTED]
    }

    @Transactional
    def "Late stage ending after the contract with an overdue installment should give the project problems"() {
        given:
            def project = this.createProject(this.today.minusDays(5))
            def stage = this.createStage(project.id, this.today.minusDays(3),
                    new InstallmentDto(value: 1000, dueDate: this.today.minusDays(1)))
        when:
            def health = this.health(project.id)
        then:
            health.level == ProjectHealthLevelDto.PROBLEMS
            this.check(health, ProjectHealthCheckTypeDto.CONTRACT_DEADLINE).result == ProjectHealthResultDto.FAILED
            def stageItem = this.check(health, ProjectHealthCheckTypeDto.STAGE_DEADLINES).items.first()
            stageItem.itemId == stage.id
            stageItem.name == "Etap 01"
            stageItem.date == this.today.minusDays(3)
            stageItem.result == ProjectHealthResultDto.FAILED
            this.check(health, ProjectHealthCheckTypeDto.STAGES_WITHIN_CONTRACT).result == ProjectHealthResultDto.WARNING
            def installmentItem = this.check(health, ProjectHealthCheckTypeDto.INSTALLMENTS_ON_TIME).items.first()
            installmentItem.stageId == stage.id
            installmentItem.amount == 1000
            installmentItem.date == this.today.minusDays(1)
            this.check(health, ProjectHealthCheckTypeDto.INSTALLMENT_DUE_DATES_SET).result == ProjectHealthResultDto.PASSED
    }

    @Transactional
    def "Installments should match the contract once every stage has one and they add up to its value"() {
        given:
            def project = this.createProject(this.today.plusDays(100))
            this.createStage(project.id, this.today.plusDays(40), new InstallmentDto(value: 1000))
            def stage = this.createStage(project.id, this.today.plusDays(50), null)
        when:
            def before = this.health(project.id)
            this.post("$PROJECTS_URI/$project.id/stages/$stage.id/installments", new InstallmentDto(value: 7000))
            this.flushAndClear()
            def after = this.health(project.id)
        then:
            def stagesBefore = this.check(before, ProjectHealthCheckTypeDto.STAGE_INSTALLMENTS_SET)
            stagesBefore.result == ProjectHealthResultDto.WARNING
            stagesBefore.area == ProjectHealthAreaDto.PAYMENTS
            stagesBefore.items*.itemId == [stage.id]
            def totalBefore = this.check(before, ProjectHealthCheckTypeDto.INSTALLMENTS_MATCH_CONTRACT)
            totalBefore.result == ProjectHealthResultDto.WARNING
            totalBefore.items*.itemType == [ProjectHealthItemTypeDto.CONTRACT]
            totalBefore.items.first().amount == 1000
            totalBefore.items.first().expectedAmount == 8000
        and:
            [ProjectHealthCheckTypeDto.STAGE_INSTALLMENTS_SET, ProjectHealthCheckTypeDto.INSTALLMENTS_MATCH_CONTRACT]
                    .every { this.check(after, it).result == ProjectHealthResultDto.PASSED && this.check(after, it).items.empty }
    }

    @Transactional
    def "Finishing a stage with an unpaid installment should warn"() {
        given:
            def project = this.createProject(this.today.plusDays(100))
            def stage = this.createStage(project.id, this.today.plusDays(50),
                    new InstallmentDto(value: 1000, dueDate: this.today.plusDays(60)))
            def taskId = this.startWork(project, stage.id)
        when:
            this.changeTaskStatus(project.id, stage.id, taskId, TaskStatusDto.DONE)
            this.flushAndClear()
        then:
            def check = this.check(this.health(project.id), ProjectHealthCheckTypeDto.FINISHED_STAGES_PAID)
            check.result == ProjectHealthResultDto.WARNING
            check.items*.stageId == [stage.id]
    }

    @Transactional
    def "Old time entry should warn until a supervision visit, and a future visit should not count"() {
        given:
            def project = this.createProject(this.today.plusDays(100))
            def stage = this.createStage(project.id, this.today.plusDays(50), null)
            def taskId = this.startWork(project, stage.id)
            this.logTime(project.id, stage.id, taskId, this.today.minusDays(20))
            this.logTime(project.id, stage.id, taskId, this.today.minusDays(40))
            def supervisionId = this.createSupervision(project.id)
            this.createVisit(supervisionId, this.today.plusDays(2))
        when:
            def before = this.check(this.health(project.id), ProjectHealthCheckTypeDto.RECENT_WORK)
            this.createVisit(supervisionId, this.today.minusDays(1))
            this.flushAndClear()
            def after = this.check(this.health(project.id), ProjectHealthCheckTypeDto.RECENT_WORK)
        then:
            before.result == ProjectHealthResultDto.WARNING
            before.items*.itemType == [ProjectHealthItemTypeDto.LAST_WORK]
            before.items*.date == [this.today.minusDays(20)]
            after.result == ProjectHealthResultDto.PASSED
    }

    @Transactional
    def "Health of all projects should have each project once, the same as on its own"() {
        given:
            def first = this.createProject(this.today.minusDays(5))
            def second = this.createProject(this.today.plusDays(100))
            this.createStage(first.id, this.today.minusDays(3), new InstallmentDto(value: 1000))
        when:
            def all = this.allHealth()
        then:
            all.findAll { it.projectId == first.id } == [this.health(first.id)]
            all.findAll { it.projectId == second.id } == [this.health(second.id)]
    }

    @Transactional
    def "Health of all projects should take the same number of queries however many projects there are"() {
        given:
            this.createProjectWithItems()
            def one = this.countQueries { this.allHealth() }
            3.times { this.createProjectWithItems() }
        when:
            def many = this.countQueries { this.allHealth() }
        then:
            one > 0
            many == one
    }

    @Transactional
    def "Project, the list of projects and the client and architect projects should carry the health of each project"() {
        given:
            def project = this.createProject(this.today.minusDays(5))
            def health = this.health(project.id)
        when:
            def projectDto = this.read(this.request(MockMvcRequestBuilders.get("$HOST:$port$PROJECTS_URI/$project.id")),
                    ProjectDto)
            def listed = MAPPER.readValue(this.request(MockMvcRequestBuilders.get("$HOST:$port$PROJECTS_URI"))
                    .contentAsString, MAPPER.getTypeFactory().constructCollectionType(List, ProjectDto))
                    .find { it.id == project.id }
            def ofClient = this.read(this.request(MockMvcRequestBuilders.get(
                    "$HOST:$port$CLIENTS_URI/${projectCreateDto.clientId}/projects")), EntityProjectsSummaryDto)
            def ofArchitect = this.read(this.request(MockMvcRequestBuilders.get(
                    "$HOST:$port$ARCHITECTS_URI/$architectId/projects")), EntityProjectsSummaryDto)
        then:
            health.checks
            projectDto.health == health
            listed.health == health
            ofClient.projects.find { it.id == project.id }.health == health
            ofArchitect.projects.find { it.id == project.id }.health == health
    }

    def "Health of a project that does not exist should return code 404"() {
        expect:
            this.request(MockMvcRequestBuilders.get("$HOST:$port$PROJECTS_URI/99999999/health")).status ==
                    HttpStatus.NOT_FOUND.value()
    }

    // Without a surrounding transaction, as in production
    def "Health and its settings should be read without a surrounding transaction"() {
        expect:
            this.request(MockMvcRequestBuilders.get("$HOST:$port$PROJECTS_URI/health")).status == HttpStatus.OK.value()
            this.settings().size() == 11
    }

    // Settings

    @Transactional
    def "Settings should start with the defaults"() {
        when:
            def settings = this.settings()
        then:
            settings*.type == ProjectHealthCheckTypeDto.values().toList()
            settings.every { it.enabled }
            settings.findAll { it.days != null }.collectEntries { [it.type, it.days] } == [
                    (ProjectHealthCheckTypeDto.CONTRACT_DEADLINE): 14,
                    (ProjectHealthCheckTypeDto.STAGE_DEADLINES)  : 7,
                    (ProjectHealthCheckTypeDto.RECENT_WORK)      : 14]
            settings.first().area == ProjectHealthAreaDto.CONTRACT
            settings.findAll { it.minDays != null }.collectEntries { [it.type, [it.minDays, it.maxDays]] } == [
                    (ProjectHealthCheckTypeDto.CONTRACT_DEADLINE): [0, 90],
                    (ProjectHealthCheckTypeDto.STAGE_DEADLINES)  : [0, 90],
                    (ProjectHealthCheckTypeDto.RECENT_WORK)      : [1, 90]]
            settings.findAll { it.days == null }.every { it.minDays == null && it.maxDays == null }
    }

    @Transactional
    def "Saved limit should change the health, and saving it again should keep the last value"() {
        given:
            def project = this.createProject(this.today.plusDays(20))
            def before = this.health(project.id).level
        when:
            def response = this.saveSetting(ProjectHealthCheckTypeDto.CONTRACT_DEADLINE, true, 10)
            this.flushAndClear()
            this.saveSetting(ProjectHealthCheckTypeDto.CONTRACT_DEADLINE, true, 30)
            this.flushAndClear()
        then:
            response.status == HttpStatus.OK.value()
            before == ProjectHealthLevelDto.NO_ISSUES
            this.health(project.id).level == ProjectHealthLevelDto.WARNINGS
            this.settings().find { it.type == ProjectHealthCheckTypeDto.CONTRACT_DEADLINE }.days == 30
    }

    @Transactional
    def "Check turned off should not be returned or count"() {
        given:
            def project = this.createProject(this.today.minusDays(1))
        when:
            this.saveSetting(ProjectHealthCheckTypeDto.CONTRACT_DEADLINE, false, 14)
            this.flushAndClear()
            def health = this.health(project.id)
        then:
            health.level == ProjectHealthLevelDto.NO_ISSUES
            this.check(health, ProjectHealthCheckTypeDto.CONTRACT_DEADLINE) == null
    }

    @Transactional
    def "Saving days out of range should return code 400 with a message and keep the settings"() {
        when:
            def response = this.saveSetting(ProjectHealthCheckTypeDto.CONTRACT_DEADLINE, true, 91)
        then:
            response.status == HttpStatus.BAD_REQUEST.value()
            response.contentAsString.contains("The number of days has to be from 0 to 90.")
            this.settings().find { it.type == ProjectHealthCheckTypeDto.CONTRACT_DEADLINE }.days == 14
    }

    @Transactional
    def "Saving settings without every check should return code 400"() {
        expect:
            this.request(MockMvcRequestBuilders.put("$HOST:$port$SETTINGS_URI"), this.settings().drop(1)).status ==
                    HttpStatus.BAD_REQUEST.value()
    }

    // Helpers

    private void createProjectWithItems() {
        def project = this.createProject(this.today.plusDays(100))
        2.times { this.createStage(project.id, this.today.plusDays(50), new InstallmentDto(value: 1000)) }
        this.createVisit(this.createSupervision(project.id), this.today)
    }

    private long countQueries(Closure<?> action) {
        this.flushAndClear()
        def statistics = this.entityManager.entityManagerFactory.unwrap(SessionFactory).statistics
        statistics.statisticsEnabled = true
        statistics.clear()
        try {
            action()
            return statistics.prepareStatementCount
        } finally {
            statistics.statisticsEnabled = false
        }
    }

    private void flushAndClear() {
        this.entityManager.flush()
        this.entityManager.clear()
    }

    private ProjectDto createProject(LocalDate deadline) {
        this.architectId = TestsHelper.createArchitect(this.architectDto, "$HOST:$port$ARCHITECTS_URI", this.mockMvc).id
        this.projectCreateDto.typeId = this.projectTypeId
        this.projectCreateDto.architectId = this.architectId
        this.projectCreateDto.clientId = TestsHelper.createClient(this.clientDto, "$HOST:$port$CLIENTS_URI",
                this.mockMvc).id
        this.projectCreateDto.deadline = this.today.plusDays(1)
        def project = TestsHelper.createProject(this.projectCreateDto, "$HOST:$port$PROJECTS_URI", this.mockMvc)
        // set directly, as the API takes no deadline in the past
        this.entityManager.createQuery("update Contract contract set contract.deadline = :deadline where contract.id = :id")
                .setParameter("deadline", deadline).setParameter("id", project.contract.id).executeUpdate()
        this.flushAndClear()
        return project
    }

    private StageDto createStage(Long projectId, LocalDate deadline, InstallmentDto installment) {
        def stageDto = this.readJson('json/stage/properStage.json', StageDto)
        stageDto.typeId = this.stageTypeId
        stageDto.architectId = this.architectId
        stageDto.deadline = deadline
        stageDto.installment = installment
        def stage = this.read(this.post("$PROJECTS_URI/$projectId/stages", stageDto), StageDto)
        this.flushAndClear()
        return stage
    }

    // Accepts the offer and starts a task, which puts the project in progress
    private Long startWork(ProjectDto project, Long stageId) {
        this.post("$CONTRACTS_URI/${project.contract.id}/status", new ContractDto(status: ContractStatusDto.ACCEPTED))
        def taskDto = this.readJson('json/task/properTask.json', TaskDto)
        taskDto.typeId = this.taskTypeId
        taskDto.architectId = this.architectId
        this.flushAndClear()
        def taskId = this.read(this.post("$PROJECTS_URI/$project.id/stages/$stageId/tasks", taskDto), TaskDto).id
        this.flushAndClear()
        this.changeTaskStatus(project.id, stageId, taskId, TaskStatusDto.IN_PROGRESS)
        this.flushAndClear()
        return taskId
    }

    private void changeTaskStatus(Long projectId, Long stageId, Long taskId, TaskStatusDto status) {
        this.post("$PROJECTS_URI/$projectId/stages/$stageId/tasks/$taskId/status", new TaskDto(status: status))
    }

    private void logTime(Long projectId, Long stageId, Long taskId, LocalDate workDate) {
        def timeEntry = this.readJson('json/timeEntry/properTimeEntry.json', TimeEntryDto)
        timeEntry.workDate = workDate
        timeEntry.architectId = this.architectId
        this.post("$PROJECTS_URI/$projectId/stages/$stageId/tasks/$taskId/time-entries", timeEntry)
    }

    private Long createSupervision(Long projectId) {
        return this.read(this.post("/supervisions", new SupervisionDto(projectId: projectId, hasInvoice: true,
                baseNetRate: 100, hourlyNetRate: 50, visitNetRate: 20)), SupervisionDto).id
    }

    private void createVisit(Long supervisionId, LocalDate day) {
        this.post("/supervisions/$supervisionId/visits",
                new SupervisionVisitDto(dateOfVisit: day, hoursCount: 1, payable: true))
    }

    private ProjectHealthDto health(Long projectId) {
        this.flushAndClear()
        def response = this.request(MockMvcRequestBuilders.get("$HOST:$port$PROJECTS_URI/$projectId/health"))
        assert response.status == HttpStatus.OK.value()
        return this.read(response, ProjectHealthDto)
    }

    private List<ProjectHealthDto> allHealth() {
        def response = this.request(MockMvcRequestBuilders.get("$HOST:$port$PROJECTS_URI/health"))
        assert response.status == HttpStatus.OK.value()
        return MAPPER.readValue(response.contentAsString,
                MAPPER.getTypeFactory().constructCollectionType(List, ProjectHealthDto))
    }

    private static ProjectHealthCheckDto check(ProjectHealthDto health, ProjectHealthCheckTypeDto type) {
        return health.checks.find { it.type == type }
    }

    private List<ProjectHealthSettingDto> settings() {
        def response = this.request(MockMvcRequestBuilders.get("$HOST:$port$SETTINGS_URI"))
        return MAPPER.readValue(response.contentAsString,
                MAPPER.getTypeFactory().constructCollectionType(List, ProjectHealthSettingDto))
    }

    private MockHttpServletResponse saveSetting(ProjectHealthCheckTypeDto type, boolean enabled, Integer days) {
        def settings = this.settings()
        def setting = settings.find { it.type == type }
        setting.enabled = enabled
        setting.days = days
        return this.request(MockMvcRequestBuilders.put("$HOST:$port$SETTINGS_URI"), settings)
    }

    private MockHttpServletResponse post(String uri, Object body) {
        def response = this.request(MockMvcRequestBuilders.post("$HOST:$port$uri"), body)
        assert response.status in [HttpStatus.OK.value(), HttpStatus.CREATED.value()]
        return response
    }

    private MockHttpServletResponse request(MockHttpServletRequestBuilder builder, Object body = null) {
        if (body != null) {
            builder.contentType("application/json").content(MAPPER.writeValueAsString(body))
        }
        return this.mockMvc.perform(builder).andReturn().response
    }

    private <T> T read(MockHttpServletResponse response, Class<T> valueType) {
        return MAPPER.readValue(response.contentAsString, valueType)
    }

    private <T> T readJson(String fileName, Class<T> valueType) {
        return MAPPER.readValue(new File(getClass().classLoader.getResource(fileName).file), valueType)
    }
}
