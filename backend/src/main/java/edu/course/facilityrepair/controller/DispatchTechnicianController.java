package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.DispatchTechnicianService;
import edu.course.facilityrepair.vo.TechnicianVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "派工")
@RestController
@RequestMapping("/api/users")
public class DispatchTechnicianController {

    private final DispatchTechnicianService dispatchTechnicianService;

    public DispatchTechnicianController(DispatchTechnicianService dispatchTechnicianService) {
        this.dispatchTechnicianService = dispatchTechnicianService;
    }

    @GetMapping("/technicians")
    @Operation(summary = "查询启用的维修员候选列表")
    public Result<List<TechnicianVO>> listTechnicians(
            @Parameter(hidden = true)
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Parameter(description = "设施分类 ID。传入时按当前任务数升序、同类已关单数降序、维修员 ID 升序排列")
            @RequestParam(required = false) @Positive Long categoryId) {
        return Result.ok(dispatchTechnicianService.listEnabledTechnicians(user, categoryId));
    }
}
