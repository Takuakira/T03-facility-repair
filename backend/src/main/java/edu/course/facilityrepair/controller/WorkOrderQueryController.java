package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.dto.WorkOrderQuery;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.WorkOrderQueryService;
import edu.course.facilityrepair.vo.PageVO;
import edu.course.facilityrepair.vo.WorkOrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/work-orders")
@Tag(name = "工单查询")
public class WorkOrderQueryController {

    private final WorkOrderQueryService service;

    public WorkOrderQueryController(WorkOrderQueryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "按权限分页查询工单")
    public Result<PageVO<WorkOrderVO>> list(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Valid @ModelAttribute @ParameterObject WorkOrderQuery query) {
        return Result.ok(service.list(user, query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询可见工单的详情")
    public Result<WorkOrderVO> detail(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id) {
        return Result.ok(service.detail(user, id));
    }
}
