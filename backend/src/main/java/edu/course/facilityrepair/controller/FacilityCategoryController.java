package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.dto.FacilityCategoryEnabledRequest;
import edu.course.facilityrepair.dto.FacilityCategoryQuery;
import edu.course.facilityrepair.dto.FacilityCategoryWriteRequest;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.FacilityCategoryService;
import edu.course.facilityrepair.vo.FacilityCategoryVO;
import edu.course.facilityrepair.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/facility-categories")
@Tag(name = "设施分类")
public class FacilityCategoryController {

    private final FacilityCategoryService service;

    public FacilityCategoryController(FacilityCategoryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询设施分类", description = "可按编码、名称和启用状态筛选")
    public Result<PageVO<FacilityCategoryVO>> list(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Valid @ModelAttribute @ParameterObject FacilityCategoryQuery query) {
        return Result.ok(service.list(user, query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询设施分类详情")
    public Result<FacilityCategoryVO> detail(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id) {
        return Result.ok(service.detail(user, id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "新增设施分类", description = "仅派工员可操作，新分类默认启用")
    public Result<FacilityCategoryVO> create(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @Valid @RequestBody FacilityCategoryWriteRequest request) {
        return Result.ok(service.create(user, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改设施分类的编码和名称", description = "仅派工员可操作")
    public Result<FacilityCategoryVO> edit(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id, @Valid @RequestBody FacilityCategoryWriteRequest request) {
        return Result.ok(service.edit(user, id, request));
    }

    @PatchMapping("/{id}/enabled")
    @Operation(summary = "启用或停用设施分类", description = "仅派工员可操作")
    public Result<FacilityCategoryVO> setEnabled(
            @Parameter(hidden = true) @RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user,
            @PathVariable @Positive long id, @Valid @RequestBody FacilityCategoryEnabledRequest request) {
        return Result.ok(service.setEnabled(user, id, request.enabled()));
    }
}
