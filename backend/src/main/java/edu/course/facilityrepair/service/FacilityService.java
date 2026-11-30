package edu.course.facilityrepair.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.dto.FacilityQuery;
import edu.course.facilityrepair.dto.FacilityWriteRequest;
import edu.course.facilityrepair.entity.Facility;
import edu.course.facilityrepair.entity.Role;
import edu.course.facilityrepair.mapper.FacilityMapper;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.FacilityVO;
import edu.course.facilityrepair.vo.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacilityService {

    private static final Logger LOG = LoggerFactory.getLogger(FacilityService.class);
    private final FacilityMapper mapper;

    public FacilityService(FacilityMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageVO<FacilityVO> list(CurrentUser user, FacilityQuery query) {
        var page = new Page<FacilityVO>(query.page(), query.size());
        return PageVO.from(mapper.selectFacilityPage(page, query, CurrentUser.require(user).role() == Role.DISPATCHER));
    }

    public FacilityVO detail(CurrentUser user, long id) {
        return find(id, CurrentUser.require(user).role() == Role.DISPATCHER);
    }

    @Transactional
    public FacilityVO create(CurrentUser user, FacilityWriteRequest request) {
        CurrentUser.require(user).requireDispatcher();
        requireCategory(request.categoryId());
        var facility = new Facility(request.categoryId(), request.code(), request.name(), request.location());
        try {
            mapper.insertFacility(facility);
        } catch (DuplicateKeyException error) {
            throw duplicateCode();
        }
        LOG.info("Facility created: operatorId={}, facilityId={}", user.id(), facility.getId());
        return find(facility.getId(), true);
    }

    @Transactional
    public FacilityVO edit(CurrentUser user, long id, FacilityWriteRequest request) {
        CurrentUser.require(user).requireDispatcher();
        find(id, true);
        requireCategory(request.categoryId());
        try {
            mapper.updateFacility(id, request);
        } catch (DuplicateKeyException error) {
            throw duplicateCode();
        }
        LOG.info("Facility edited: operatorId={}, facilityId={}", user.id(), id);
        return find(id, true);
    }

    @Transactional
    public FacilityVO setEnabled(CurrentUser user, long id, boolean enabled) {
        CurrentUser.require(user).requireDispatcher();
        mapper.updateEnabled(id, enabled);
        FacilityVO facility = find(id, true);
        LOG.info("Facility enabled status updated: operatorId={}, facilityId={}, enabled={}", user.id(), id, enabled);
        return facility;
    }

    public void requireReportable(long facilityId) {
        if (!mapper.isReportable(facilityId)) {
            throw ApiException.invalid("设施不存在或设施、分类已停用，无法报修");
        }
    }

    private FacilityVO find(long id, boolean dispatcher) {
        FacilityVO facility = mapper.selectFacility(id, dispatcher);
        if (facility == null) {
            throw ApiException.notFound("设施不存在");
        }
        return facility;
    }

    private void requireCategory(long id) {
        if (!mapper.categoryExists(id)) {
            throw ApiException.invalid("设施分类不存在");
        }
    }

    private static ApiException duplicateCode() {
        return new ApiException(HttpStatus.CONFLICT, "DUPLICATE_KEY", "设施编码已存在");
    }
}
