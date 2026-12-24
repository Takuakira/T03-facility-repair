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

    // 从维修员出发保留尚未接单的新人。按工单计数，同一单返工多轮也只算一次。
    @Select("""
            SELECT u.id, u.username, u.display_name,
                   SUM(CASE WHEN w.status IN ('ASSIGNED', 'REPAIRING', 'REWORK_REQUIRED')
                            THEN 1 ELSE 0 END) AS active_order_count,
                   SUM(CASE WHEN w.status = 'CLOSED' AND f.category_id = #{categoryId}
                            THEN 1 ELSE 0 END) AS category_completed_count
            FROM sys_user u
            LEFT JOIN work_order w ON w.assignee_id = u.id
            LEFT JOIN facility f ON f.id = w.facility_id
            WHERE u.role = 'TECHNICIAN' AND u.enabled = TRUE
            GROUP BY u.id, u.username, u.display_name
            ORDER BY active_order_count ASC, category_completed_count DESC, u.id ASC
            """)
    List<TechnicianVO> selectRecommendedTechnicians(@Param("categoryId") Long categoryId);

    @Select("SELECT id, username, display_name FROM sys_user "
            + "WHERE id = #{id} AND role = 'TECHNICIAN' AND enabled = TRUE")
    TechnicianVO selectEnabledTechnician(@Param("id") Long id);
}
