package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.dto.AssignWorkOrderRequest;
import edu.course.facilityrepair.dto.CloseWorkOrderRequest;
import edu.course.facilityrepair.dto.FinishWorkOrderRequest;
import edu.course.facilityrepair.dto.StartWorkOrderRequest;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.WorkOrderTransitionService;
import edu.course.facilityrepair.vo.WorkOrderActionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "工单流转")
@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderTransitionController {

    private final WorkOrderTransitionService transitionService;

    public WorkOrderTransitionController(WorkOrderTransitionService transitionService) {
        this.transitionService = transitionService;
    }

    @PostMapping("/{id}/assign")
    @Operation(summary = "派工员指派维修员")
    public Result<WorkOrderActionVO> assign(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable("id") long id,
            @Valid @RequestBody AssignWorkOrderRequest request) {
        return Result.ok(transitionService.assign(user, id, request));
    }

    @PostMapping("/{id}/start")
    @Operation(summary = "维修员开始维修或返工")
    public Result<WorkOrderActionVO> start(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable("id") long id,
            @Valid @RequestBody StartWorkOrderRequest request) {
        return Result.ok(transitionService.start(user, id, request));
    }

    @PostMapping("/{id}/finish")
    @Operation(summary = "维修员提交维修结果")
    public Result<WorkOrderActionVO> finish(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable("id") long id,
            @Valid @RequestBody FinishWorkOrderRequest request) {
        return Result.ok(transitionService.finish(user, id, request));
    }

    @PostMapping("/{id}/close")
    @Operation(summary = "派工员关闭已验收工单")
    public Result<WorkOrderActionVO> close(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable("id") long id,
            @Valid @RequestBody CloseWorkOrderRequest request) {
        return Result.ok(transitionService.close(user, id, request));
    }
}
