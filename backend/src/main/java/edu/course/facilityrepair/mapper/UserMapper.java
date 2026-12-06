package edu.course.facilityrepair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.course.facilityrepair.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
