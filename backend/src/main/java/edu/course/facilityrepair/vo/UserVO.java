package edu.course.facilityrepair.vo;

import edu.course.facilityrepair.entity.Role;

public record UserVO(Long id, String username, String displayName, Role role, boolean enabled) {
}
