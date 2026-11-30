package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.StatisticsService;
import edu.course.facilityrepair.vo.StatisticsSummaryVO;
import edu.course.facilityrepair.vo.StatusCountVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/statistics")
@Tag(name = "统计")
public class StatisticsController {

    private final StatisticsService service;

    public StatisticsController(StatisticsService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    @Operation(summary = "查询平均处理时长和返工单数")
    public Result<StatisticsSummaryVO> summary(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        return Result.ok(service.summary(user, from, to));
    }

    @GetMapping("/status-distribution")
    @Operation(summary = "查询各状态的工单数量")
    public Result<List<StatusCountVO>> statusDistribution(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        return Result.ok(service.statusDistribution(user, from, to));
    }
}
