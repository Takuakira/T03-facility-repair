package edu.course.facilityrepair;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.course.facilityrepair.common.ResultCode;
import edu.course.facilityrepair.controller.WorkOrderTransitionController;
import edu.course.facilityrepair.dto.AssignWorkOrderRequest;
import edu.course.facilityrepair.entity.Role;
import edu.course.facilityrepair.exception.BusinessException;
import edu.course.facilityrepair.exception.GlobalExceptionHandler;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.WorkOrderTransitionService;
import edu.course.facilityrepair.vo.WorkOrderActionVO;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * 工单流转的事务回滚与并发冲突集成测试。
 *
 * <p>本类刻意不使用 {@code @Transactional}：只有让业务方法真正提交或回滚，才能验证「更新工单 →
 * 写入维修记录 → 写入状态日志」这一多表写入的原子性。每个用例前后自行还原工单 9、11 的种子状态。
 *
 * <p>前置条件：数据库已执行 database/schema.sql 与 database/seed.sql。
 * 仅在环境变量 {@code T03_MYSQL_TEST=true} 时执行，默认 {@code mvn test} 跳过；执行清理 SQL 与
 * 触发器操作前由 {@link TestDatabaseGuard} 校验为专用测试库。
 */
@SpringBootTest(properties = "mybatis-plus.configuration.local-cache-scope=statement")
@EnabledIfEnvironmentVariable(named = "T03_MYSQL_TEST", matches = "true")
class WorkOrderRollbackIntegrationTest {

    /** 注入到状态日志表上的触发器，模拟日志写入失败，用于验证多表写入的整体回滚。 */
    private static final String BLOCK_STATUS_LOG_TRIGGER = """
            CREATE TRIGGER trg_block_status_log BEFORE INSERT ON work_order_status_log
            FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '测试注入：状态日志写入失败'
            """;

    @Autowired
    private WorkOrderTransitionController transitionController;

    @Autowired
    private WorkOrderTransitionService transitionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(transitionController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        restoreSeedState();
    }

    @AfterEach
    void restoreSeedState() {
        TestDatabaseGuard.requireTestDatabase(jdbcTemplate);
        jdbcTemplate.execute("DROP TRIGGER IF EXISTS trg_block_status_log");
        jdbcTemplate.update("DELETE FROM repair_record WHERE work_order_id = 9");
        jdbcTemplate.update("UPDATE work_order SET status = 'REPAIRING', version = 2, repair_round = 1, "
                + "assignee_id = 9, closed_at = NULL, updated_at = '2026-11-22 09:20:00.000' WHERE id = 9");
        jdbcTemplate.update("DELETE FROM work_order_status_log WHERE work_order_id = 9 "
                + "AND changed_at > '2026-11-23 00:00:00.000'");
        jdbcTemplate.update("DELETE FROM work_order_status_log WHERE work_order_id = 11 "
                + "AND to_status = 'ASSIGNED'");
        jdbcTemplate.update("UPDATE work_order SET status = 'PENDING_ASSIGNMENT', version = 0, "
                + "repair_round = 0, assignee_id = NULL, closed_at = NULL, "
                + "updated_at = '2026-11-23 09:00:00.000' WHERE id = 11");
    }

    @Test
    @DisplayName("维修记录唯一键冲突时，已提交的工单状态更新一并回滚")
    void failedRepairRecordRollsBackWorkOrderUpdate() throws Exception {
        // 第 1 轮已有维修记录，再次完工会在唯一键 uk_repair_order_round 上冲突
        jdbcTemplate.update("INSERT INTO repair_record "
                + "(work_order_id, technician_id, round_no, summary, finished_at) "
                + "VALUES (9, 9, 1, '占位记录', '2026-12-02 00:00:00.000')");

        mockMvc.perform(post("/api/work-orders/9/finish")
                        .requestAttr(CurrentUser.ATTRIBUTE, new CurrentUser(9, Role.TECHNICIAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":2,\"summary\":\"重复轮次触发回滚\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_KEY"));

        assertThat(orderStatus(9)).isEqualTo("REPAIRING");
        assertThat(orderVersion(9)).isEqualTo(2);
        assertThat(repairRecordCount(9)).isEqualTo(1);
        assertThat(statusLogCount(9)).isEqualTo(3);
    }

    @Test
    @DisplayName("状态日志写入失败时，工单更新与维修记录整体回滚并返回 500")
    void statusLogFailureRollsBackOrderAndRepairRecord() throws Exception {
        assertThat(repairRecordCount(9)).isZero();
        jdbcTemplate.execute(BLOCK_STATUS_LOG_TRIGGER);

        mockMvc.perform(post("/api/work-orders/9/finish")
                        .requestAttr(CurrentUser.ATTRIBUTE, new CurrentUser(9, Role.TECHNICIAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":2,\"summary\":\"状态日志写入失败触发回滚\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));

        assertThat(orderStatus(9)).isEqualTo("REPAIRING");
        assertThat(orderVersion(9)).isEqualTo(2);
        assertThat(orderClosedAt(9)).isNull();
        assertThat(repairRecordCount(9)).isZero();
        assertThat(statusLogCount(9)).isEqualTo(3);
    }

    @Test
    @DisplayName("过期版本派工返回 409，且不产生任何写入")
    void staleVersionAssignLeavesNoSideEffects() throws Exception {
        mockMvc.perform(post("/api/work-orders/11/assign")
                        .requestAttr(CurrentUser.ATTRIBUTE, new CurrentUser(7, Role.DISPATCHER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":3,\"technicianId\":9}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        assertThat(orderStatus(11)).isEqualTo("PENDING_ASSIGNMENT");
        assertThat(orderVersion(11)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT assignee_id FROM work_order WHERE id = 11", Long.class)).isNull();
        assertThat(statusLogCount(11)).isEqualTo(1);
    }

    @Test
    @DisplayName("并发派工只有一个请求成功，另一个返回 409，且只追加一条日志")
    void concurrentAssignKeepsSingleWinner() throws Exception {
        int attempts = 2;
        CyclicBarrier barrier = new CyclicBarrier(attempts);
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        List<Future<Object>> results = new ArrayList<>();
        try {
            long[][] callers = {{7, 9}, {8, 10}};
            for (long[] caller : callers) {
                long dispatcherId = caller[0];
                long technicianId = caller[1];
                results.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    try {
                        WorkOrderActionVO action = transitionService.assign(
                                new CurrentUser(dispatcherId, Role.DISPATCHER),
                                11L,
                                new AssignWorkOrderRequest(0, technicianId, null));
                        return action;
                    } catch (BusinessException ex) {
                        return ex;
                    }
                }));
            }
            pool.shutdown();

            List<WorkOrderActionVO> winners = new ArrayList<>();
            List<BusinessException> conflicts = new ArrayList<>();
            for (Future<Object> result : results) {
                Object value = result.get(30, TimeUnit.SECONDS);
                if (value instanceof WorkOrderActionVO action) {
                    winners.add(action);
                } else {
                    conflicts.add((BusinessException) value);
                }
            }

            assertThat(winners).hasSize(1);
            assertThat(conflicts).hasSize(1);
            assertThat(conflicts.get(0).getCode()).isEqualTo(ResultCode.VERSION_CONFLICT);
            assertThat(winners.get(0).status()).isEqualTo("ASSIGNED");
            assertThat(winners.get(0).version()).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }

        assertThat(orderStatus(11)).isEqualTo("ASSIGNED");
        assertThat(orderVersion(11)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT assignee_id FROM work_order WHERE id = 11", Long.class)).isIn(9L, 10L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM work_order_status_log WHERE work_order_id = 11", Integer.class))
                .isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM work_order_status_log WHERE work_order_id = 11 "
                        + "AND to_status = 'ASSIGNED'", Integer.class)).isEqualTo(1);
    }

    private String orderStatus(long id) {
        return jdbcTemplate.queryForObject("SELECT status FROM work_order WHERE id = ?", String.class, id);
    }

    private Integer orderVersion(long id) {
        return jdbcTemplate.queryForObject("SELECT version FROM work_order WHERE id = ?", Integer.class, id);
    }

    private Object orderClosedAt(long id) {
        return jdbcTemplate.queryForObject("SELECT closed_at FROM work_order WHERE id = ?", Object.class, id);
    }

    private Integer repairRecordCount(long workOrderId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM repair_record WHERE work_order_id = ?", Integer.class, workOrderId);
    }

    private Integer statusLogCount(long workOrderId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM work_order_status_log WHERE work_order_id = ?", Integer.class, workOrderId);
    }
}
