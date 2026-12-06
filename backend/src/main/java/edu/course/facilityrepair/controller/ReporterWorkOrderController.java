package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.dto.WorkOrderAcceptRequest;
import edu.course.facilityrepair.dto.WorkOrderCreateRequest;
import edu.course.facilityrepair.dto.WorkOrderRejectRequest;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.ReporterWorkOrderService;
import edu.course.facilityrepair.vo.WorkOrderActionVO;
import edu.course.facilityrepair.vo.WorkOrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/work-orders")
@Tag(name = "报修与验收")
public class ReporterWorkOrderController {

    private final ReporterWorkOrderService service;

    public ReporterWorkOrderController(ReporterWorkOrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "提交报修", description = "报修人提交新工单并获取工单详情")
    public Result<WorkOrderVO> create(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Valid @RequestBody WorkOrderCreateRequest request) {
        return Result.ok(service.create(user, request));
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "验收通过", description = "报修人验收自己提交的待验收工单")
    public Result<WorkOrderActionVO> accept(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id,
            @Valid @RequestBody WorkOrderAcceptRequest request) {
        return Result.ok(service.accept(user, id, request));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "验收退回", description = "报修人填写退回原因，要求对自己提交的待验收工单返工")
    public Result<WorkOrderActionVO> reject(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id,
            @Valid @RequestBody WorkOrderRejectRequest request) {
        return Result.ok(service.reject(user, id, request));
    }
}
