package edu.course.facilityrepair.vo;

public record FacilityVO(
        long id,
        long categoryId,
        String categoryName,
        String code,
        String name,
        String location,
        boolean enabled,
        boolean categoryEnabled) {
}
