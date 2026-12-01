package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record WorkOrderCreateRequest(
        @NotNull UUID requestId,
        @NotNull @Positive Long facilityId,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 1000) String description) {
}
