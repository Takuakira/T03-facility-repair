package edu.course.facilityrepair.service;

import edu.course.facilityrepair.common.DateRange;
import edu.course.facilityrepair.entity.WorkOrderStatus;
import edu.course.facilityrepair.mapper.StatisticsMapper;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.StatisticsSummaryVO;
import edu.course.facilityrepair.vo.StatusCountVO;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class StatisticsService {

    private final StatisticsMapper mapper;

    public StatisticsService(StatisticsMapper mapper) {
        this.mapper = mapper;
    }

    public StatisticsSummaryVO summary(CurrentUser user, OffsetDateTime from, OffsetDateTime to) {
        CurrentUser.require(user).requireDispatcher();
        return mapper.selectSummary(DateRange.fromOffsets(from, to));
    }

    public List<StatusCountVO> statusDistribution(CurrentUser user, OffsetDateTime from, OffsetDateTime to) {
        CurrentUser.require(user).requireDispatcher();
        var counts = new EnumMap<WorkOrderStatus, Long>(WorkOrderStatus.class);
        for (StatusCountVO row : mapper.countByStatus(DateRange.fromOffsets(from, to))) {
            counts.put(row.status(), row.count());
        }
        return Arrays.stream(WorkOrderStatus.values())
                .map(status -> new StatusCountVO(status, counts.getOrDefault(status, 0L)))
                .toList();
    }
}
