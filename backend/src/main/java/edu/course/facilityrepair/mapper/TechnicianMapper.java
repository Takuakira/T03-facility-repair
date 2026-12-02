package edu.course.facilityrepair.mapper;

import edu.course.facilityrepair.vo.TechnicianVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TechnicianMapper {

    @Select("SELECT id, username, display_name FROM sys_user "
            + "WHERE role = 'TECHNICIAN' AND enabled = TRUE ORDER BY id")
    List<TechnicianVO> selectEnabledTechnicians();

    @Select("SELECT id, username, display_name FROM sys_user "
            + "WHERE id = #{id} AND role = 'TECHNICIAN' AND enabled = TRUE")
    TechnicianVO selectEnabledTechnician(@Param("id") Long id);
}
