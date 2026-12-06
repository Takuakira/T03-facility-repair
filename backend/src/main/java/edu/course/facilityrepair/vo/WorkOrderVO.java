package edu.course.facilityrepair.vo;

import edu.course.facilityrepair.entity.WorkOrderStatus;
import java.time.LocalDateTime;

public record WorkOrderVO(
        long id,
        long facilityId,
        String facilityName,
        long categoryId,
        String categoryName,
        long reporterId,
        String reporterName,
        Long assigneeId,
        String assigneeName,
        String title,
        String description,
        WorkOrderStatus status,
        int repairRound,
        int version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime closedAt) {
}
