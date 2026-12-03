package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.service.WorkOrderHistoryService;
import edu.course.facilityrepair.vo.RepairRecordVO;
import edu.course.facilityrepair.vo.StatusLogVO;
import edu.course.facilityrepair.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;


import java.util.List;

@Tag(name = "工单历史")
@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderHistoryController {

    private final WorkOrderHistoryService historyService;

    public WorkOrderHistoryController(WorkOrderHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/{id}/status-logs")
    @Operation(summary = "查询工单状态日志")
    public Result<List<StatusLogVO>> statusLogs(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable("id") long id) {
        return Result.ok(historyService.statusLogs(user, id));
    }

    @GetMapping("/{id}/repair-records")
    @Operation(summary = "查询工单维修记录")
    public Result<List<RepairRecordVO>> repairRecords(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable("id") long id) {
        return Result.ok(historyService.repairRecords(user, id));
    }
}
