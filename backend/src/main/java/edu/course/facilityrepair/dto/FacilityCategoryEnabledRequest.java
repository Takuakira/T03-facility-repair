package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotNull;

public record FacilityCategoryEnabledRequest(@NotNull Boolean enabled) {
}
