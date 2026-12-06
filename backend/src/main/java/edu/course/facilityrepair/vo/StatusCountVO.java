package edu.course.facilityrepair.vo;

import edu.course.facilityrepair.entity.WorkOrderStatus;

public record StatusCountVO(WorkOrderStatus status, long count) {
}
