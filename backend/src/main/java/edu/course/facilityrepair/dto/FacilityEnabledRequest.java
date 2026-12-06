package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotNull;

public record FacilityEnabledRequest(@NotNull Boolean enabled) {
}
