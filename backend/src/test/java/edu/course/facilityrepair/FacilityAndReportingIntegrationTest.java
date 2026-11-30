package edu.course.facilityrepair;

import com.jayway.jsonpath.JsonPath;
import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.controller.FacilityController;
import edu.course.facilityrepair.controller.QueryApiExceptionHandler;
import edu.course.facilityrepair.controller.StatisticsController;
import edu.course.facilityrepair.controller.WorkOrderQueryController;
import edu.course.facilityrepair.entity.Role;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.FacilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.transaction.TransactionalTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@TestExecutionListeners({DependencyInjectionTestExecutionListener.class, TransactionalTestExecutionListener.class})
@EnabledIfEnvironmentVariable(named = "T03_MYSQL_TEST", matches = "true")
class FacilityAndReportingIntegrationTest {

    private static final String IDENTITY = CurrentUser.ATTRIBUTE;
    private static final CurrentUser REPORTER = new CurrentUser(1, Role.REQUESTER);
    private static final CurrentUser DISPATCHER = new CurrentUser(7, Role.DISPATCHER);
    private static final CurrentUser TECHNICIAN = new CurrentUser(9, Role.TECHNICIAN);
    private static final String FACILITY = """
            {"categoryId":1,"code":"QA-FACILITY","name":"测试设施","location":"测试楼"}
            """;
    private static final String FROM = "2026-11-20T09:00:00+09:00";
    private static final String TO = "2026-11-24T09:00:00+09:00";

    @Autowired private FacilityController facilityController;
    @Autowired private WorkOrderQueryController workOrderController;
    @Autowired private StatisticsController statisticsController;
    @Autowired private FacilityService facilityService;
    @Autowired private JdbcTemplate jdbc;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(facilityController, workOrderController, statisticsController)
                .setControllerAdvice(new QueryApiExceptionHandler())
                .build();
    }

    @Test
    void restrictsFacilityWritesAndHidesInactiveFacilitiesAndCategories() throws Exception {
        mvc.perform(get("/api/facilities")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/facilities").requestAttr(IDENTITY, REPORTER)
                        .contentType(MediaType.APPLICATION_JSON).content(FACILITY))
                .andExpect(status().isForbidden());
        String response = mvc.perform(post("/api/facilities").requestAttr(IDENTITY, DISPATCHER)
                        .contentType(MediaType.APPLICATION_JSON).content(FACILITY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.data.id");

        mvc.perform(put("/api/facilities/{id}", id).requestAttr(IDENTITY, DISPATCHER)
                        .contentType(MediaType.APPLICATION_JSON).content(FACILITY.replace("测试楼", "测试楼二层")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.location").value("测试楼二层"));
        mvc.perform(get("/api/facilities").requestAttr(IDENTITY, REPORTER)
                        .param("categoryId", "1").param("keyword", "QA-FACILITY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1));
        facilityService.requireReportable(id.longValue());
        mvc.perform(patch("/api/facilities/{id}/enabled", id).requestAttr(IDENTITY, DISPATCHER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.enabled").value(false));
        mvc.perform(get("/api/facilities/{id}", id).requestAttr(IDENTITY, REPORTER))
                .andExpect(status().isNotFound());
        assertThatThrownBy(() -> facilityService.requireReportable(id.longValue())).isInstanceOf(ApiException.class);

        jdbc.update("UPDATE facility_category SET enabled = FALSE WHERE id = 1");
        mvc.perform(get("/api/facilities/1").requestAttr(IDENTITY, DISPATCHER))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.categoryEnabled").value(false));
        mvc.perform(get("/api/facilities/1").requestAttr(IDENTITY, TECHNICIAN))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/facilities").requestAttr(IDENTITY, REPORTER).param("categoryId", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        assertThatThrownBy(() -> facilityService.requireReportable(1)).isInstanceOf(ApiException.class);
    }

    @Test
    void filtersWorkOrderPageAndDetailByTheSameViewer() throws Exception {
        mvc.perform(get("/api/work-orders").requestAttr(IDENTITY, REPORTER).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(7));
        mvc.perform(get("/api/work-orders").requestAttr(IDENTITY, REPORTER).param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(1));
        mvc.perform(get("/api/work-orders").requestAttr(IDENTITY, TECHNICIAN)
                        .param("status", "CLOSED").param("facilityId", "1").param("keyword", "间歇闪烁")
                        .param("from", "2026-11-20T18:00:00+09:00").param("to", "2026-11-20T19:00:00+09:00"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].facilityName").value("照明控制面板"));
        mvc.perform(get("/api/work-orders/2").requestAttr(IDENTITY, REPORTER))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/work-orders/2").requestAttr(IDENTITY, TECHNICIAN))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/work-orders/11").requestAttr(IDENTITY, DISPATCHER))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING_ASSIGNMENT"));
    }

    @Test
    void reportsSeedMetricsAndZeroFillsEmptyStatusBuckets() throws Exception {
        mvc.perform(get("/api/statistics/summary").requestAttr(IDENTITY, DISPATCHER).param("from", FROM).param("to", TO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.averageHandlingMinutes").value(86.67))
                .andExpect(jsonPath("$.data.reworkedOrders").value(3));
        mvc.perform(get("/api/statistics/status-distribution").requestAttr(IDENTITY, DISPATCHER)
                        .param("from", FROM).param("to", TO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(7))
                .andExpect(jsonPath("$.data[6].status").value("CLOSED"))
                .andExpect(jsonPath("$.data[6].count").value(6));
        mvc.perform(get("/api/statistics/status-distribution").requestAttr(IDENTITY, DISPATCHER)
                        .param("from", "2026-11-24T00:00:00Z").param("to", "2026-11-25T00:00:00Z"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(7))
                .andExpect(jsonPath("$.data[6].count").value(0));
        mvc.perform(get("/api/statistics/summary").requestAttr(IDENTITY, REPORTER).param("from", FROM).param("to", TO))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void validatesParametersAndMapsFacilityCodeConflicts() throws Exception {
        mvc.perform(get("/api/facilities").requestAttr(IDENTITY, REPORTER).param("size", "101"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/work-orders/0").requestAttr(IDENTITY, REPORTER))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get("/api/statistics/summary").requestAttr(IDENTITY, DISPATCHER).param("from", TO).param("to", FROM))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post("/api/facilities").requestAttr(IDENTITY, DISPATCHER)
                        .contentType(MediaType.APPLICATION_JSON).content(FACILITY.replace("QA-FACILITY", "FAC-01")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_KEY"));
    }
}
