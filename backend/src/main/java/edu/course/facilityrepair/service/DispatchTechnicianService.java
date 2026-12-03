package edu.course.facilityrepair.service;

import edu.course.facilityrepair.mapper.TechnicianMapper;
import edu.course.facilityrepair.vo.TechnicianVO;
import org.springframework.stereotype.Service;
import edu.course.facilityrepair.security.CurrentUser;


import java.util.List;

@Service
public class DispatchTechnicianService {

    private final TechnicianMapper technicianMapper;

    public DispatchTechnicianService(TechnicianMapper technicianMapper) {
        this.technicianMapper = technicianMapper;
    }

    public List<TechnicianVO> listEnabledTechnicians(CurrentUser user) {
        CurrentUser.require(user).requireDispatcher();
        return technicianMapper.selectEnabledTechnicians();
    }
}
