package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FinishWorkOrderRequest(
        @NotNull(message = "version 不能为空")
        @Min(value = 0, message = "version 不能为负数")
        Integer version,

        @NotBlank(message = "维修内容不能为空")
        @Size(max = 1000, message = "维修内容不能超过 1000 字")
        String summary,

        @Size(max = 500, message = "备注不能超过 500 字")
        String note) {
}
