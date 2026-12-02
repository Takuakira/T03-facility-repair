package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartWorkOrderRequest(
        @NotNull(message = "version 不能为空")
        @Min(value = 0, message = "version 不能为负数")
        Integer version,

        @Size(max = 500, message = "备注不能超过 500 字")
        String note) {
}
