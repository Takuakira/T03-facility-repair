package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.dto.FacilityEnabledRequest;
import edu.course.facilityrepair.dto.FacilityQuery;
import edu.course.facilityrepair.dto.FacilityWriteRequest;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.FacilityService;
import edu.course.facilityrepair.vo.FacilityVO;
import edu.course.facilityrepair.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/facilities")
@Tag(name = "设施")
public class FacilityController {

    private final FacilityService service;

    public FacilityController(FacilityService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询设施")
    public Result<PageVO<FacilityVO>> list(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Valid @ModelAttribute @ParameterObject FacilityQuery query) {
        return Result.ok(service.list(user, query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询设施详情")
    public Result<FacilityVO> detail(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id) {
        return Result.ok(service.detail(user, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增设施")
    public Result<FacilityVO> create(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Valid @RequestBody FacilityWriteRequest request) {
        return Result.ok(service.create(user, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改设施")
    public Result<FacilityVO> edit(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id, @Valid @RequestBody FacilityWriteRequest request) {
        return Result.ok(service.edit(user, id, request));
    }

    @PatchMapping("/{id}/enabled")
    @Operation(summary = "启用或停用设施")
    public Result<FacilityVO> setEnabled(
            @Parameter(hidden = true) @RequestAttribute(value = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id, @Valid @RequestBody FacilityEnabledRequest request) {
        return Result.ok(service.setEnabled(user, id, request.enabled()));
    }
}
