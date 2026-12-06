package edu.course.facilityrepair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.course.facilityrepair.entity.WorkOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface WorkOrderMapper extends BaseMapper<WorkOrder> {

    int transition(@Param("id") Long id,
                   @Param("fromStatus") String fromStatus,
                   @Param("toStatus") String toStatus,
                   @Param("expectedVersion") Integer expectedVersion,
                   @Param("now") LocalDateTime now,
                   @Param("assigneeId") Long assigneeId,
                   @Param("repairRound") Integer repairRound,
                   @Param("closedAt") LocalDateTime closedAt);
}
