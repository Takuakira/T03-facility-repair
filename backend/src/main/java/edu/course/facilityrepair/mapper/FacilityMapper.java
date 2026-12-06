package edu.course.facilityrepair.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.course.facilityrepair.dto.FacilityWriteRequest;
import edu.course.facilityrepair.dto.FacilityQuery;
import edu.course.facilityrepair.entity.Facility;
import edu.course.facilityrepair.vo.FacilityVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FacilityMapper {

    IPage<FacilityVO> selectFacilityPage(IPage<FacilityVO> page, @Param("query") FacilityQuery query,
                                        @Param("dispatcher") boolean dispatcher);

    FacilityVO selectFacility(@Param("id") long id, @Param("dispatcher") boolean dispatcher);

    boolean categoryExists(@Param("categoryId") long categoryId);

    boolean isReportable(@Param("id") long id);

    int insertFacility(Facility facility);

    int updateFacility(@Param("id") long id, @Param("request") FacilityWriteRequest request);

    int updateEnabled(@Param("id") long id, @Param("enabled") boolean enabled);
}
