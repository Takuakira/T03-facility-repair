package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record WorkOrderAcceptRequest(
        @NotNull @PositiveOrZero Integer version,
        @Size(max = 500) String note) {
}
