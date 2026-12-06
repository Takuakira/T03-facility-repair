package edu.course.facilityrepair.dto;

import edu.course.facilityrepair.entity.WorkOrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import org.springframework.format.annotation.DateTimeFormat;

public record WorkOrderQuery(
        @Positive Integer page,
        @Positive @Max(100) Integer size,
        WorkOrderStatus status,
        @Positive Long facilityId,
        @Size(max = 100) String keyword,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {

    public WorkOrderQuery {
        page = page == null ? 1 : page;
        size = size == null ? 20 : size;
        keyword = keyword == null ? null : keyword.strip();
    }
}
