package edu.course.facilityrepair;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.course.facilityrepair.common.ResultCode;
import edu.course.facilityrepair.controller.DispatchTechnicianController;
import edu.course.facilityrepair.controller.WorkOrderHistoryController;
import edu.course.facilityrepair.controller.WorkOrderTransitionController;
import edu.course.facilityrepair.dto.AssignWorkOrderRequest;
import edu.course.facilityrepair.dto.CloseWorkOrderRequest;
import edu.course.facilityrepair.dto.FinishWorkOrderRequest;
import edu.course.facilityrepair.dto.StartWorkOrderRequest;
import edu.course.facilityrepair.dto.WorkOrderAcceptRequest;
import edu.course.facilityrepair.dto.WorkOrderCreateRequest;
import edu.course.facilityrepair.dto.WorkOrderRejectRequest;
import edu.course.facilityrepair.entity.Role;
import edu.course.facilityrepair.exception.BusinessException;
import edu.course.facilityrepair.exception.GlobalExceptionHandler;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.WorkOrderTransitionService;
import edu.course.facilityrepair.vo.WorkOrderActionVO;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

/**
 * 工单状态流转集成测试。
 *
 * <p>前置条件：目标库已依次执行 database/schema.sql 与 database/seed.sql（工单 1、6、7、9、10、11
 * 分别处于 CLOSED、ACCEPTED、PENDING_ACCEPTANCE、REPAIRING、ASSIGNED、PENDING_ASSIGNMENT）。
 * 类级 {@link Transactional} 保证用例结束后数据自动回滚，不污染种子库。
 * 仅在环境变量 {@code T03_MYSQL_TEST=true} 时执行，默认 {@code mvn test} 跳过；连接前由
 * {@link TestDatabaseGuard} 校验为专用测试库。
 */
@SpringBootTest(properties = "mybatis-plus.configuration.local-cache-scope=statement")
@Transactional
@EnabledIfEnvironmentVariable(named = "T03_MYSQL_TEST", matches = "true")
class WorkOrderFlowIntegrationTest {

    @Autowired
    private DispatchTechnicianController dispatchTechnicianController;

    @Autowired
    private WorkOrderTransitionController transitionController;

    @Autowired
    private WorkOrderHistoryController historyController;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private WorkOrderTransitionService transitionService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TestDatabaseGuard.requireTestDatabase(jdbcTemplate);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        dispatchTechnicianController, transitionController, historyController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("派工候选列表只返回启用状态的维修员")
    void dispatcherCanListEnabledTechniciansOnly() throws Exception {
        mockMvc.perform(as(get("/api/users/technicians"), 7, Role.DISPATCHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].activeOrderCount").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data[0].categoryCompletedCount").doesNotHaveJsonPath());

        jdbcTemplate.update("UPDATE sys_user SET enabled = FALSE WHERE id = 10");

        mockMvc.perform(as(get("/api/users/technicians"), 7, Role.DISPATCHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(9));
        recommendations(2).andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(9));
    }

    @Test
    @DisplayName("派工优先考虑当前任务数，任务数相同看同类关单数，再按编号排序")
    void ranksTechniciansByLoadThenCategoryHistory() throws Exception {
        // 供电工单 2、12 各有两轮维修，按工单统计为两单。
        recommendations(2)
                .andExpect(jsonPath("$.data[0].id").value(9))
                .andExpect(jsonPath("$.data[0].activeOrderCount").value(1))
                .andExpect(jsonPath("$.data[0].categoryCompletedCount").value(0))
                .andExpect(jsonPath("$.data[1].activeOrderCount").value(2))
                .andExpect(jsonPath("$.data[1].categoryCompletedCount").value(2));

        assign(11, 7, 0, 9).andExpect(status().isOk());
        recommendations(2)
                .andExpect(jsonPath("$.data[0].id").value(10))
                .andExpect(jsonPath("$.data[1].activeOrderCount").value(2));
        recommendations(7)
                .andExpect(jsonPath("$.data[0].id").value(9))
                .andExpect(jsonPath("$.data[1].id").value(10));
    }

    private ResultActions recommendations(long categoryId) throws Exception {
        return mockMvc.perform(as(get("/api/users/technicians")
                        .param("categoryId", String.valueOf(categoryId)), 7, Role.DISPATCHER))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("正常闭环：派工、开工、完工、验收、关单")
    void fullFlowFromAssignToClose() throws Exception {
        assign(11, 7, 0, 9)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.version").value(1))
                .andExpect(jsonPath("$.data.repairRound").value(0));

        start(11, 9, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REPAIRING"))
                .andExpect(jsonPath("$.data.version").value(2))
                .andExpect(jsonPath("$.data.repairRound").value(1));

        finish(11, 9, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_ACCEPTANCE"))
                .andExpect(jsonPath("$.data.version").value(3));

        WorkOrderActionVO accepted = acceptAs(11, 5, 3);
        assertThat(accepted.status()).isEqualTo("ACCEPTED");
        assertThat(accepted.version()).isEqualTo(4);

        close(11, 7, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.version").value(5));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM work_order WHERE id = 11", String.class)).isEqualTo("CLOSED");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT closed_at FROM work_order WHERE id = 11", LocalDateTime.class)).isNotNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT repair_round FROM work_order WHERE id = 11", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM work_order_status_log WHERE work_order_id = 11", Integer.class)).isEqualTo(6);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM repair_record WHERE work_order_id = 11", Integer.class)).isEqualTo(1);

        mockMvc.perform(as(get("/api/work-orders/11/status-logs"), 7, Role.DISPATCHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(6))
                .andExpect(jsonPath("$.data[0].fromStatus").value(nullValue()))
                .andExpect(jsonPath("$.data[0].toStatus").value("PENDING_ASSIGNMENT"))
                .andExpect(jsonPath("$.data[5].toStatus").value("CLOSED"));

        mockMvc.perform(as(get("/api/work-orders/11/repair-records"), 5, Role.REQUESTER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].roundNo").value(1))
                .andExpect(jsonPath("$.data[0].technicianId").value(9));
    }

    @Test
    @DisplayName("退回返工：轮次递增并生成第二轮维修记录")
    void rejectThenReworkProducesSecondRound() throws Exception {
        WorkOrderActionVO rejected = rejectAs(7, 1, 3, "现场仍有异响");
        assertThat(rejected.status()).isEqualTo("REWORK_REQUIRED");
        assertThat(rejected.version()).isEqualTo(4);

        start(7, 9, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REPAIRING"))
                .andExpect(jsonPath("$.data.repairRound").value(2));

        finish(7, 9, 5)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_ACCEPTANCE"));

        WorkOrderActionVO accepted = acceptAs(7, 1, 6);
        assertThat(accepted.status()).isEqualTo("ACCEPTED");

        close(7, 7, 7)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.repairRound").value(2));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM repair_record WHERE work_order_id = 7", Integer.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM work_order_status_log WHERE work_order_id = 7", Integer.class)).isEqualTo(9);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT note FROM work_order_status_log WHERE work_order_id = 7 AND to_status = 'REWORK_REQUIRED'",
                String.class)).isEqualTo("现场仍有异响");
    }

    @Test
    @DisplayName("流转历史与维修记录按角色数据范围过滤")
    void historyRespectsDataScope() throws Exception {
        mockMvc.perform(as(get("/api/work-orders/7/status-logs"), 1, Role.REQUESTER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        mockMvc.perform(as(get("/api/work-orders/7/status-logs"), 2, Role.REQUESTER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(as(get("/api/work-orders/7/status-logs"), 10, Role.TECHNICIAN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(as(get("/api/work-orders/7/repair-records"), 9, Role.TECHNICIAN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(as(get("/api/work-orders/7/repair-records"), 10, Role.TECHNICIAN))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("未登录返回 401，角色越权返回 403")
    void roleAndAuthenticationChecks() throws Exception {
        mockMvc.perform(get("/api/users/technicians"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(as(get("/api/users/technicians"), 1, Role.REQUESTER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assignAs(11, 1, Role.REQUESTER, 0, 9)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        closeAs(11, 9, Role.TECHNICIAN, 0)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("非法流转与乐观锁版本冲突")
    void invalidTransitionAndVersionConflict() throws Exception {
        close(11, 7, 0)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));

        assign(11, 7, 3, 9)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"))
                .andExpect(jsonPath("$.message").value("工单已更新，请刷新后重试"));

        finish(10, 10, 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    @DisplayName("停用维修员不能被指派")
    void disabledTechnicianCannotBeAssigned() throws Exception {
        jdbcTemplate.update("UPDATE sys_user SET enabled = FALSE WHERE id = 10");

        assign(11, 7, 0, 10)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("维修员不存在或已停用"));
    }

    @Test
    @DisplayName("建单写入首条状态日志，重复 requestId 返回 409")
    void createWritesFirstLogAndRejectsDuplicateRequest() {
        UUID requestId = UUID.randomUUID();
        WorkOrderActionVO created = transitionService.create(
                new CurrentUser(5, Role.REQUESTER),
                new WorkOrderCreateRequest(requestId, 1L, "重复提交测试", "第一次提交"));
        assertThat(created.status()).isEqualTo("PENDING_ASSIGNMENT");
        assertThat(created.version()).isZero();
        assertThat(created.repairRound()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM work_order_status_log WHERE work_order_id = ?",
                Integer.class, created.id())).isEqualTo(1);

        assertThatThrownBy(() -> transitionService.create(
                new CurrentUser(5, Role.REQUESTER),
                new WorkOrderCreateRequest(requestId, 1L, "重复提交测试", "第二次提交")))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.DUPLICATE_REQUEST));
    }

    @Test
    @DisplayName("建单拒绝不存在或已停用的设施")
    void createRejectsUnavailableFacility() {
        assertThatThrownBy(() -> transitionService.create(
                new CurrentUser(5, Role.REQUESTER),
                new WorkOrderCreateRequest(UUID.randomUUID(), 99L, "无效设施", "测试")))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.VALIDATION_ERROR));
    }

    @ParameterizedTest(name = "[{index}] {0} 在不可用状态下被拒绝")
    @MethodSource("invalidTransitions")
    @DisplayName("状态机矩阵：每个动作在非源状态下均返回 INVALID_TRANSITION")
    void rejectsActionOutsideSourceStatus(String action, long orderId, long userId, Role role, int version) {
        assertThatThrownBy(() -> invoke(action, orderId, userId, role, version))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResultCode.INVALID_TRANSITION));
    }

    /**
     * 使用种子库现有工单，覆盖 assign、start、finish、accept、reject、close 六个动作在非源状态下的拒绝路径。
     * 工单当前状态与版本：1 CLOSED v5、6 ACCEPTED v4、7 PENDING_ACCEPTANCE v3、9 REPAIRING v2、
     * 10 ASSIGNED v1、11 PENDING_ASSIGNMENT v0。
     */
    static Stream<Arguments> invalidTransitions() {
        Role dispatcher = Role.DISPATCHER;
        Role technician = Role.TECHNICIAN;
        Role requester = Role.REQUESTER;
        return Stream.of(
                // 派工：只允许 PENDING_ASSIGNMENT
                Arguments.of("assign", 10L, 7L, dispatcher, 1),
                Arguments.of("assign", 9L, 7L, dispatcher, 2),
                Arguments.of("assign", 7L, 7L, dispatcher, 3),
                Arguments.of("assign", 6L, 7L, dispatcher, 4),
                Arguments.of("assign", 1L, 7L, dispatcher, 5),
                // 开工：只允许 ASSIGNED、REWORK_REQUIRED（10 号工单为 ASSIGNED，属合法源状态，不列入）
                Arguments.of("start", 9L, 9L, technician, 2),
                Arguments.of("start", 7L, 9L, technician, 3),
                Arguments.of("start", 6L, 10L, technician, 4),
                Arguments.of("start", 1L, 9L, technician, 5),
                // 完工：只允许 REPAIRING
                Arguments.of("finish", 10L, 10L, technician, 1),
                Arguments.of("finish", 7L, 9L, technician, 3),
                Arguments.of("finish", 6L, 10L, technician, 4),
                Arguments.of("finish", 1L, 9L, technician, 5),
                // 验收通过：只允许 PENDING_ACCEPTANCE
                Arguments.of("accept", 11L, 5L, requester, 0),
                Arguments.of("accept", 10L, 4L, requester, 1),
                Arguments.of("accept", 9L, 3L, requester, 2),
                Arguments.of("accept", 6L, 6L, requester, 4),
                Arguments.of("accept", 1L, 1L, requester, 5),
                // 退回返工：只允许 PENDING_ACCEPTANCE
                Arguments.of("reject", 11L, 5L, requester, 0),
                Arguments.of("reject", 10L, 4L, requester, 1),
                Arguments.of("reject", 9L, 3L, requester, 2),
                Arguments.of("reject", 6L, 6L, requester, 4),
                Arguments.of("reject", 1L, 1L, requester, 5),
                // 关单：只允许 ACCEPTED
                Arguments.of("close", 11L, 7L, dispatcher, 0),
                Arguments.of("close", 10L, 7L, dispatcher, 1),
                Arguments.of("close", 9L, 7L, dispatcher, 2),
                Arguments.of("close", 7L, 7L, dispatcher, 3),
                Arguments.of("close", 1L, 7L, dispatcher, 5));
    }

    private void invoke(String action, long orderId, long userId, Role role, int version) {
        CurrentUser user = new CurrentUser(userId, role);
        switch (action) {
            case "assign" -> transitionService.assign(
                    user, orderId, new AssignWorkOrderRequest(version, 9L, null));
            case "start" -> transitionService.start(
                    user, orderId, new StartWorkOrderRequest(version, null));
            case "finish" -> transitionService.finish(
                    user, orderId, new FinishWorkOrderRequest(version, "矩阵测试维修内容", null));
            case "accept" -> transitionService.accept(
                    user, orderId, new WorkOrderAcceptRequest(version, null));
            case "reject" -> transitionService.reject(
                    user, orderId, new WorkOrderRejectRequest(version, "矩阵测试退回原因"));
            case "close" -> transitionService.close(
                    user, orderId, new CloseWorkOrderRequest(version, null));
            default -> throw new IllegalArgumentException("未知动作：" + action);
        }
    }

    private WorkOrderActionVO acceptAs(long id, long userId, int version) {
        return transitionService.accept(
                new CurrentUser(userId, Role.REQUESTER), id, new WorkOrderAcceptRequest(version, null));
    }

    private WorkOrderActionVO rejectAs(long id, long userId, int version, String reason) {
        return transitionService.reject(
                new CurrentUser(userId, Role.REQUESTER), id, new WorkOrderRejectRequest(version, reason));
    }

    private ResultActions assign(long id, long userId, int version, long technicianId) throws Exception {
        return assignAs(id, userId, Role.DISPATCHER, version, technicianId);
    }

    private ResultActions assignAs(long id, long userId, Role role, int version, long technicianId) throws Exception {
        return mockMvc.perform(as(post("/api/work-orders/" + id + "/assign"), userId, role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"technicianId\":" + technicianId + "}"));
    }

    private ResultActions start(long id, long userId, int version) throws Exception {
        return mockMvc.perform(as(post("/api/work-orders/" + id + "/start"), userId, Role.TECHNICIAN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"));
    }

    private ResultActions finish(long id, long userId, int version) throws Exception {
        return mockMvc.perform(as(post("/api/work-orders/" + id + "/finish"), userId, Role.TECHNICIAN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"summary\":\"更换损坏部件并复测通过\"}"));
    }

    private ResultActions close(long id, long userId, int version) throws Exception {
        return closeAs(id, userId, Role.DISPATCHER, version);
    }

    private ResultActions closeAs(long id, long userId, Role role, int version) throws Exception {
        return mockMvc.perform(as(post("/api/work-orders/" + id + "/close"), userId, role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"));
    }

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder builder, long userId, Role role) {
        return builder.requestAttr(CurrentUser.ATTRIBUTE, new CurrentUser(userId, role));
    }
}
