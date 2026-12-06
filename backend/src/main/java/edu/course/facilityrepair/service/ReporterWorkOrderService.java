package edu.course.facilityrepair.service;

import edu.course.facilityrepair.dto.WorkOrderAcceptRequest;
import edu.course.facilityrepair.dto.WorkOrderCreateRequest;
import edu.course.facilityrepair.dto.WorkOrderRejectRequest;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.WorkOrderActionVO;
import edu.course.facilityrepair.vo.WorkOrderVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporterWorkOrderService {

    private final WorkOrderTransitionService transitionService;
    private final WorkOrderQueryService queryService;

    public ReporterWorkOrderService(WorkOrderTransitionService transitionService,
                                    WorkOrderQueryService queryService) {
        this.transitionService = transitionService;
        this.queryService = queryService;
    }

    @Transactional
    public WorkOrderVO create(CurrentUser user, WorkOrderCreateRequest request) {
        WorkOrderActionVO created = transitionService.create(user, request);
        return queryService.detail(user, created.id());
    }

    public WorkOrderActionVO accept(CurrentUser user, long workOrderId, WorkOrderAcceptRequest request) {
        return transitionService.accept(user, workOrderId, request);
    }

    public WorkOrderActionVO reject(CurrentUser user, long workOrderId, WorkOrderRejectRequest request) {
        return transitionService.reject(user, workOrderId, request);
    }
}
