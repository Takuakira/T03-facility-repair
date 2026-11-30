package edu.course.facilityrepair.vo;

import java.math.BigDecimal;

public record StatisticsSummaryVO(BigDecimal averageHandlingMinutes, long reworkedOrders) {
}
