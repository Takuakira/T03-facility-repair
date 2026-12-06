package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AssignWorkOrderRequest(
        @NotNull(message = "version 不能为空")
        @Min(value = 0, message = "version 不能为负数")
        Integer version,

        @NotNull(message = "technicianId 不能为空")
        @Positive(message = "technicianId 必须为正数")
        Long technicianId,

        @Size(max = 500, message = "备注不能超过 500 字")
        String note) {
}
