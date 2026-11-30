package edu.course.facilityrepair.mapper;

import edu.course.facilityrepair.common.DateRange;
import edu.course.facilityrepair.vo.StatisticsSummaryVO;
import edu.course.facilityrepair.vo.StatusCountVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StatisticsMapper {

    StatisticsSummaryVO selectSummary(DateRange range);

    List<StatusCountVO> countByStatus(DateRange range);
}
