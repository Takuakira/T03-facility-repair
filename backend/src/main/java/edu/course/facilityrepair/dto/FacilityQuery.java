package edu.course.facilityrepair.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FacilityQuery(
        @Positive Integer page,
        @Positive @Max(100) Integer size,
        @Positive Long categoryId,
        @Size(max = 120) String keyword,
        Boolean enabled) {

    public FacilityQuery {
        page = page == null ? 1 : page;
        size = size == null ? 20 : size;
        keyword = keyword == null ? null : keyword.strip();
    }
}
