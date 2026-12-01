package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserLoginDTO(
        @NotBlank @Size(max = 32) String username,
        @NotBlank @Size(max = 72) String password) {
}
