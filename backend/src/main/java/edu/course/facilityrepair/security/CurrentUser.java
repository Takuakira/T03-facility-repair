package edu.course.facilityrepair.security;

import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.entity.Role;
import java.util.Objects;
import org.springframework.http.HttpStatus;

public record CurrentUser(long id, Role role) {

    public static final String ATTRIBUTE = "currentUser";

    public CurrentUser {
        if (id <= 0) {
            throw new IllegalArgumentException("User ID must be positive");
        }
        Objects.requireNonNull(role, "role");
    }

    public static CurrentUser require(CurrentUser user) {
        if (user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录");
        }
        return user;
    }

    public void requireDispatcher() {
        if (role != Role.DISPATCHER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "该操作需要派工员权限");
        }
    }
}
