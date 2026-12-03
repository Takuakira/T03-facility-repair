package edu.course.facilityrepair.service;

import edu.course.facilityrepair.mapper.RepairRecordMapper;
import edu.course.facilityrepair.mapper.WorkOrderStatusLogMapper;
import edu.course.facilityrepair.vo.RepairRecordVO;
import edu.course.facilityrepair.vo.StatusLogVO;
import org.springframework.stereotype.Service;
import edu.course.facilityrepair.security.CurrentUser;


import java.util.List;

@Service
public class WorkOrderHistoryService {

    private final WorkOrderAccessService accessService;
    private final WorkOrderStatusLogMapper statusLogMapper;
    private final RepairRecordMapper repairRecordMapper;

    public WorkOrderHistoryService(WorkOrderAccessService accessService,
                                   WorkOrderStatusLogMapper statusLogMapper,
                                   RepairRecordMapper repairRecordMapper) {
        this.accessService = accessService;
        this.statusLogMapper = statusLogMapper;
        this.repairRecordMapper = repairRecordMapper;
    }

    public List<StatusLogVO> statusLogs(CurrentUser user, long workOrderId) {
        accessService.loadVisible(user, workOrderId);
        return statusLogMapper.selectByOrderId(workOrderId);
    }

    public List<RepairRecordVO> repairRecords(CurrentUser user, long workOrderId) {
        accessService.loadVisible(user, workOrderId);
        return repairRecordMapper.selectByOrderId(workOrderId);
    }
}
