package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FacilityWriteRequest(
        @NotNull @Positive Long categoryId,
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 80) String name,
        @NotBlank @Size(max = 120) String location) {

    public FacilityWriteRequest {
        code = code == null ? null : code.strip();
        name = name == null ? null : name.strip();
        location = location == null ? null : location.strip();
    }
}
