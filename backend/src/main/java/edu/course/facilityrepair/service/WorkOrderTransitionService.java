package edu.course.facilityrepair.service;

import edu.course.facilityrepair.common.ResultCode;
import edu.course.facilityrepair.dto.*;
import edu.course.facilityrepair.entity.*;
import edu.course.facilityrepair.exception.BusinessException;
import edu.course.facilityrepair.mapper.*;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.TechnicianVO;
import edu.course.facilityrepair.vo.WorkOrderActionVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Service
public class WorkOrderTransitionService {

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderStatusLogMapper statusLogMapper;
    private final RepairRecordMapper repairRecordMapper;
    private final TechnicianMapper technicianMapper;
    private final FacilityMapper facilityMapper;
    private final WorkOrderAccessService accessService;

    public WorkOrderTransitionService(WorkOrderMapper workOrderMapper,
                                      WorkOrderStatusLogMapper statusLogMapper,
                                      RepairRecordMapper repairRecordMapper,
                                      TechnicianMapper technicianMapper,
                                      FacilityMapper facilityMapper,
                                      WorkOrderAccessService accessService) {
        this.workOrderMapper = workOrderMapper;
        this.statusLogMapper = statusLogMapper;
        this.repairRecordMapper = repairRecordMapper;
        this.technicianMapper = technicianMapper;
        this.facilityMapper = facilityMapper;
        this.accessService = accessService;
    }

    @Transactional
    public WorkOrderActionVO create(CurrentUser user, WorkOrderCreateRequest request) {
        CurrentUser principal = requireRole(user, Role.REQUESTER);
        if (!facilityMapper.isReportable(request.facilityId())) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "设施不存在或已停用");
        }
        LocalDateTime now = now();
        WorkOrder order = new WorkOrder();
        order.setRequestId(request.requestId().toString());
        order.setReporterId(principal.id());
        order.setFacilityId(request.facilityId());
        order.setTitle(request.title().trim());
        order.setDescription(request.description().trim());
        order.setStatus(WorkOrderStatus.PENDING_ASSIGNMENT.name());
        order.setRepairRound(0);
        order.setVersion(0);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        try {
            workOrderMapper.insert(order);
        } catch (DataIntegrityViolationException ex) {
            throw mapCreateConflict(ex);
        }
        appendLog(order.getId(), principal, null, WorkOrderStatus.PENDING_ASSIGNMENT, "提交报修", now);
        return action(order);
    }

    @Transactional
    public WorkOrderActionVO assign(CurrentUser user, long workOrderId, AssignWorkOrderRequest request) {
        CurrentUser principal = CurrentUser.require(user);
        principal.requireDispatcher();
        WorkOrder order = accessService.loadVisible(principal, workOrderId);
        checkVersion(order, request.version());
        requireStatus(order, WorkOrderStatus.PENDING_ASSIGNMENT);
        TechnicianVO technician = technicianMapper.selectEnabledTechnician(request.technicianId());
        if (technician == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "维修员不存在或已停用");
        }
        LocalDateTime now = now();
        transition(order, WorkOrderStatus.PENDING_ASSIGNMENT, WorkOrderStatus.ASSIGNED,
                now, technician.getId(), null, null);
        appendLog(order.getId(), principal, WorkOrderStatus.PENDING_ASSIGNMENT, WorkOrderStatus.ASSIGNED,
                noteOrDefault(request.note(), "已指派给" + technician.getUsername()), now);
        return action(order);
    }

    @Transactional
    public WorkOrderActionVO start(CurrentUser user, long workOrderId, StartWorkOrderRequest request) {
        CurrentUser principal = requireRole(user, Role.TECHNICIAN);
        WorkOrder order = accessService.loadVisible(principal, workOrderId);
        checkVersion(order, request.version());
        WorkOrderStatus fromStatus;
        int nextRound;
        if (WorkOrderStatus.ASSIGNED.name().equals(order.getStatus())) {
            fromStatus = WorkOrderStatus.ASSIGNED;
            nextRound = 1;
        } else if (WorkOrderStatus.REWORK_REQUIRED.name().equals(order.getStatus())) {
            fromStatus = WorkOrderStatus.REWORK_REQUIRED;
            nextRound = order.getRepairRound() + 1;
        } else {
            throw invalidTransition(order);
        }
        LocalDateTime now = now();
        transition(order, fromStatus, WorkOrderStatus.REPAIRING, now, null, nextRound, null);
        appendLog(order.getId(), principal, fromStatus, WorkOrderStatus.REPAIRING,
                noteOrDefault(request.note(), nextRound == 1 ? "开始现场检修" : "开始第 " + nextRound + " 轮维修"), now);
        return action(order);
    }

    @Transactional
    public WorkOrderActionVO finish(CurrentUser user, long workOrderId, FinishWorkOrderRequest request) {
        CurrentUser principal = requireRole(user, Role.TECHNICIAN);
        WorkOrder order = accessService.loadVisible(principal, workOrderId);
        checkVersion(order, request.version());
        requireStatus(order, WorkOrderStatus.REPAIRING);
        LocalDateTime now = now();
        int round = order.getRepairRound();
        transition(order, WorkOrderStatus.REPAIRING, WorkOrderStatus.PENDING_ACCEPTANCE,
                now, null, null, null);
        RepairRecord record = new RepairRecord();
        record.setWorkOrderId(order.getId());
        record.setTechnicianId(principal.id());
        record.setRoundNo(round);
        record.setSummary(request.summary().trim());
        record.setFinishedAt(now);
        try {
            repairRecordMapper.insert(record);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(ResultCode.DUPLICATE_KEY);
        }
        appendLog(order.getId(), principal, WorkOrderStatus.REPAIRING, WorkOrderStatus.PENDING_ACCEPTANCE,
                noteOrDefault(request.note(), "第 " + round + " 轮维修完成"), now);
        return action(order);
    }

    @Transactional
    public WorkOrderActionVO accept(CurrentUser user, long workOrderId, WorkOrderAcceptRequest request) {
        CurrentUser principal = requireRole(user, Role.REQUESTER);
        WorkOrder order = accessService.loadVisible(principal, workOrderId);
        checkVersion(order, request.version());
        requireStatus(order, WorkOrderStatus.PENDING_ACCEPTANCE);
        LocalDateTime now = now();
        transition(order, WorkOrderStatus.PENDING_ACCEPTANCE, WorkOrderStatus.ACCEPTED,
                now, null, null, null);
        appendLog(order.getId(), principal, WorkOrderStatus.PENDING_ACCEPTANCE, WorkOrderStatus.ACCEPTED,
                noteOrDefault(request.note(), "现场验收通过"), now);
        return action(order);
    }

    @Transactional
    public WorkOrderActionVO reject(CurrentUser user, long workOrderId, WorkOrderRejectRequest request) {
        CurrentUser principal = requireRole(user, Role.REQUESTER);
        WorkOrder order = accessService.loadVisible(principal, workOrderId);
        checkVersion(order, request.version());
        requireStatus(order, WorkOrderStatus.PENDING_ACCEPTANCE);
        LocalDateTime now = now();
        transition(order, WorkOrderStatus.PENDING_ACCEPTANCE, WorkOrderStatus.REWORK_REQUIRED,
                now, null, null, null);
        appendLog(order.getId(), principal, WorkOrderStatus.PENDING_ACCEPTANCE, WorkOrderStatus.REWORK_REQUIRED,
                request.reason().trim(), now);
        return action(order);
    }

    @Transactional
    public WorkOrderActionVO close(CurrentUser user, long workOrderId, CloseWorkOrderRequest request) {
        CurrentUser principal = CurrentUser.require(user);
        principal.requireDispatcher();
        WorkOrder order = accessService.loadVisible(principal, workOrderId);
        checkVersion(order, request.version());
        requireStatus(order, WorkOrderStatus.ACCEPTED);
        LocalDateTime now = now();
        transition(order, WorkOrderStatus.ACCEPTED, WorkOrderStatus.CLOSED,
                now, null, null, now);
        appendLog(order.getId(), principal, WorkOrderStatus.ACCEPTED, WorkOrderStatus.CLOSED,
                noteOrDefault(request.note(), "确认归档"), now);
        return action(order);
    }

    private void transition(WorkOrder order,
                            WorkOrderStatus fromStatus,
                            WorkOrderStatus toStatus,
                            LocalDateTime now,
                            Long assigneeId,
                            Integer repairRound,
                            LocalDateTime closedAt) {
        int updated = workOrderMapper.transition(order.getId(), fromStatus.name(), toStatus.name(),
                order.getVersion(), now, assigneeId, repairRound, closedAt);
        if (updated == 0) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        order.setStatus(toStatus.name());
        order.setVersion(order.getVersion() + 1);
        order.setUpdatedAt(now);
        if (assigneeId != null) {
            order.setAssigneeId(assigneeId);
        }
        if (repairRound != null) {
            order.setRepairRound(repairRound);
        }
        if (closedAt != null) {
            order.setClosedAt(closedAt);
        }
    }

    private void appendLog(long workOrderId,
                           CurrentUser principal,
                           WorkOrderStatus fromStatus,
                           WorkOrderStatus toStatus,
                           String note,
                           LocalDateTime now) {
        WorkOrderStatusLog log = new WorkOrderStatusLog();
        log.setWorkOrderId(workOrderId);
        log.setOperatorId(principal.id());
        log.setFromStatus(fromStatus == null ? null : fromStatus.name());
        log.setToStatus(toStatus.name());
        log.setNote(note);
        log.setChangedAt(now);
        statusLogMapper.insert(log);
    }

    private void checkVersion(WorkOrder order, int requestVersion) {
        if (!Objects.equals(order.getVersion(), requestVersion)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private void requireStatus(WorkOrder order, WorkOrderStatus expected) {
        if (!expected.name().equals(order.getStatus())) {
            throw invalidTransition(order);
        }
    }

    private CurrentUser requireRole(CurrentUser user, Role required) {
        CurrentUser principal = CurrentUser.require(user);
        if (principal.role() != required) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return principal;
    }

    private BusinessException invalidTransition(WorkOrder order) {
        return new BusinessException(ResultCode.INVALID_TRANSITION,
                "当前状态 " + order.getStatus() + " 不支持该操作");
    }

    private BusinessException mapCreateConflict(DataIntegrityViolationException ex) {
        Throwable cause = ex.getMostSpecificCause();
        String message = cause == null ? ex.getMessage() : cause.getMessage();
        if (message != null && message.contains("uk_order_reporter_request")) {
            return new BusinessException(ResultCode.DUPLICATE_REQUEST);
        }
        return new BusinessException(ResultCode.DUPLICATE_KEY);
    }

    private WorkOrderActionVO action(WorkOrder order) {
        return new WorkOrderActionVO(order.getId(), order.getStatus(), order.getVersion(), order.getRepairRound());
    }

    private String noteOrDefault(String note, String fallback) {
        return note == null || note.isBlank() ? fallback : note.trim();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
