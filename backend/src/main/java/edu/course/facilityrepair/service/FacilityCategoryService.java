package edu.course.facilityrepair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.course.facilityrepair.common.ResultCode;
import edu.course.facilityrepair.dto.FacilityCategoryQuery;
import edu.course.facilityrepair.dto.FacilityCategoryWriteRequest;
import edu.course.facilityrepair.entity.FacilityCategory;
import edu.course.facilityrepair.entity.Role;
import edu.course.facilityrepair.exception.BusinessException;
import edu.course.facilityrepair.mapper.FacilityCategoryMapper;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.FacilityCategoryVO;
import edu.course.facilityrepair.vo.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class FacilityCategoryService {

    private static final Logger LOG = LoggerFactory.getLogger(FacilityCategoryService.class);

    private final FacilityCategoryMapper mapper;

    public FacilityCategoryService(FacilityCategoryMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageVO<FacilityCategoryVO> list(CurrentUser user, FacilityCategoryQuery query) {
        CurrentUser viewer = CurrentUser.require(user);
        LambdaQueryWrapper<FacilityCategory> conditions = visibleCategories(viewer)
                .eq(query.enabled() != null, FacilityCategory::getEnabled, query.enabled());
        if (StringUtils.hasText(query.keyword())) {
            conditions.and(match -> match.like(FacilityCategory::getCode, query.keyword())
                    .or().like(FacilityCategory::getName, query.keyword()));
        }
        conditions.orderByDesc(FacilityCategory::getId);

        Page<FacilityCategory> page = mapper.selectPage(new Page<>(query.page(), query.size()), conditions);
        return PageVO.from(page.convert(FacilityCategoryService::toVO));
    }

    public FacilityCategoryVO detail(CurrentUser user, long id) {
        return findVisible(id, CurrentUser.require(user));
    }

    public FacilityCategoryVO create(CurrentUser user, FacilityCategoryWriteRequest request) {
        CurrentUser operator = CurrentUser.require(user);
        operator.requireDispatcher();

        FacilityCategory category = new FacilityCategory();
        category.setCode(request.code());
        category.setName(request.name());
        category.setEnabled(true);
        try {
            mapper.insert(category);
        } catch (DuplicateKeyException exception) {
            throw duplicateCode();
        }
        LOG.info("新增设施分类，操作人 ID={}，分类 ID={}", operator.id(), category.getId());
        return toVO(category);
    }

    @Transactional
    public FacilityCategoryVO edit(CurrentUser user, long id, FacilityCategoryWriteRequest request) {
        CurrentUser operator = CurrentUser.require(user);
        operator.requireDispatcher();

        try {
            mapper.update(Wrappers.<FacilityCategory>lambdaUpdate()
                    .eq(FacilityCategory::getId, id)
                    .set(FacilityCategory::getCode, request.code())
                    .set(FacilityCategory::getName, request.name()));
        } catch (DuplicateKeyException exception) {
            throw duplicateCode();
        }

        FacilityCategoryVO category = findVisible(id, operator);
        LOG.info("编辑设施分类，操作人 ID={}，分类 ID={}", operator.id(), id);
        return category;
    }

    @Transactional
    public FacilityCategoryVO setEnabled(CurrentUser user, long id, boolean enabled) {
        CurrentUser operator = CurrentUser.require(user);
        operator.requireDispatcher();

        mapper.update(Wrappers.<FacilityCategory>lambdaUpdate()
                .eq(FacilityCategory::getId, id)
                .set(FacilityCategory::getEnabled, enabled));
        FacilityCategoryVO category = findVisible(id, operator);
        LOG.info("修改设施分类启用状态，操作人 ID={}，分类 ID={}，enabled={}", operator.id(), id, enabled);
        return category;
    }

    private FacilityCategoryVO findVisible(long id, CurrentUser user) {
        FacilityCategory category = mapper.selectOne(visibleCategories(user).eq(FacilityCategory::getId, id));
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "设施分类不存在");
        }
        return toVO(category);
    }

    private static LambdaQueryWrapper<FacilityCategory> visibleCategories(CurrentUser user) {
        return Wrappers.<FacilityCategory>lambdaQuery()
                .eq(user.role() != Role.DISPATCHER, FacilityCategory::getEnabled, true);
    }

    private static BusinessException duplicateCode() {
        return new BusinessException(ResultCode.DUPLICATE_KEY, "设施分类编码已存在");
    }

    private static FacilityCategoryVO toVO(FacilityCategory category) {
        return new FacilityCategoryVO(category.getId(), category.getCode(), category.getName(),
                Boolean.TRUE.equals(category.getEnabled()));
    }
}
