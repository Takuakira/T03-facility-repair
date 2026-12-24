package edu.course.facilityrepair.service;

import edu.course.facilityrepair.mapper.TechnicianMapper;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.vo.TechnicianVO;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DispatchTechnicianService {

    private final TechnicianMapper technicianMapper;

    public DispatchTechnicianService(TechnicianMapper technicianMapper) {
        this.technicianMapper = technicianMapper;
    }

    public List<TechnicianVO> listEnabledTechnicians(CurrentUser user, Long categoryId) {
        CurrentUser.require(user).requireDispatcher();
        if (categoryId == null) {
            return technicianMapper.selectEnabledTechnicians();
        }
        return technicianMapper.selectRecommendedTechnicians(categoryId);
    }
}
