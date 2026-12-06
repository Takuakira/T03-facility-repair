package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.service.DispatchTechnicianService;
import edu.course.facilityrepair.vo.TechnicianVO;
import edu.course.facilityrepair.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import java.util.List;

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
            @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user) {
        return Result.ok(dispatchTechnicianService.listEnabledTechnicians(user));
    }
}
