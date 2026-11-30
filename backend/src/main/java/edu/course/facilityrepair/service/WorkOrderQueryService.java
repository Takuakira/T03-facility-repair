package edu.course.facilityrepair.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.common.DateRange;
import edu.course.facilityrepair.dto.WorkOrderQuery;
import edu.course.facilityrepair.mapper.WorkOrderQueryMapper;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.PageVO;
import edu.course.facilityrepair.vo.WorkOrderVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkOrderQueryService {

    private final WorkOrderQueryMapper mapper;

    public WorkOrderQueryService(WorkOrderQueryMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageVO<WorkOrderVO> list(CurrentUser user, WorkOrderQuery query) {
        CurrentUser viewer = CurrentUser.require(user);
        var range = DateRange.fromOffsets(query.from(), query.to());
        var page = new Page<WorkOrderVO>(query.page(), query.size());
        return PageVO.from(mapper.selectWorkOrderPage(page, query, range, viewer));
    }

    public WorkOrderVO detail(CurrentUser user, long id) {
        WorkOrderVO order = mapper.selectWorkOrder(id, CurrentUser.require(user));
        if (order == null) {
            throw ApiException.notFound("工单不存在");
        }
        return order;
    }
}
