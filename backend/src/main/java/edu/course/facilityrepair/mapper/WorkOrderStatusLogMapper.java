package edu.course.facilityrepair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.course.facilityrepair.entity.WorkOrderStatusLog;
import edu.course.facilityrepair.vo.StatusLogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WorkOrderStatusLogMapper extends BaseMapper<WorkOrderStatusLog> {

    List<StatusLogVO> selectByOrderId(@Param("workOrderId") Long workOrderId);
}
