package edu.course.facilityrepair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.course.facilityrepair.entity.RepairRecord;
import edu.course.facilityrepair.vo.RepairRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RepairRecordMapper extends BaseMapper<RepairRecord> {

    List<RepairRecordVO> selectByOrderId(@Param("workOrderId") Long workOrderId);
}
