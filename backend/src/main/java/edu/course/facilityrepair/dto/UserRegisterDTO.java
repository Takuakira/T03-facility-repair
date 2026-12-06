package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegisterDTO(
        @NotBlank @Size(max = 32) String username,
        @NotBlank @Size(min = 6, max = 72) String password,
        @NotBlank @Size(max = 50) String displayName) {
}
