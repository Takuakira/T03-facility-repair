package edu.course.facilityrepair.common;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public record DateRange(LocalDateTime from, LocalDateTime to) {

    public static DateRange fromOffsets(OffsetDateTime from, OffsetDateTime to) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw ApiException.invalid("from 必须早于 to");
        }
        return new DateRange(toUtc(from), toUtc(to));
    }

    private static LocalDateTime toUtc(OffsetDateTime time) {
        return time == null ? null : time.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }
}
