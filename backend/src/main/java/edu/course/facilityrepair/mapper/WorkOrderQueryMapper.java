package edu.course.facilityrepair.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.course.facilityrepair.common.DateRange;
import edu.course.facilityrepair.dto.WorkOrderQuery;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.WorkOrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WorkOrderQueryMapper {

    IPage<WorkOrderVO> selectWorkOrderPage(IPage<WorkOrderVO> page, @Param("query") WorkOrderQuery query,
                                          @Param("range") DateRange range, @Param("viewer") CurrentUser viewer);

    WorkOrderVO selectWorkOrder(@Param("id") long id, @Param("viewer") CurrentUser viewer);
}
