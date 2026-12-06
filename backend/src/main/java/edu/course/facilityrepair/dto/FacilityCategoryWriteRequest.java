package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FacilityCategoryWriteRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 60) String name) {

    public FacilityCategoryWriteRequest {
        code = code == null ? null : code.strip();
        name = name == null ? null : name.strip();
    }
}
