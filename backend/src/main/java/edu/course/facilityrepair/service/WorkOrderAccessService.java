package edu.course.facilityrepair.service;

import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.entity.WorkOrder;
import edu.course.facilityrepair.mapper.WorkOrderMapper;
import org.springframework.stereotype.Service;
import edu.course.facilityrepair.security.CurrentUser;


import java.util.Objects;

@Service
public class WorkOrderAccessService {

    private final WorkOrderMapper workOrderMapper;

    public WorkOrderAccessService(WorkOrderMapper workOrderMapper) {
        this.workOrderMapper = workOrderMapper;
    }

    public WorkOrder loadVisible(CurrentUser user, long workOrderId) {
        CurrentUser viewer = CurrentUser.require(user);
        WorkOrder order = workOrderMapper.selectById(workOrderId);
        if (order == null || !isVisible(order, viewer)) {
            throw ApiException.notFound("工单不存在");
        }
        return order;
    }

    private boolean isVisible(WorkOrder order, CurrentUser viewer) {
        return switch (viewer.role()) {
            case DISPATCHER -> true;
            case REQUESTER -> Objects.equals(order.getReporterId(), viewer.id());
            case TECHNICIAN -> Objects.equals(order.getAssigneeId(), viewer.id());
        };
    }
}
