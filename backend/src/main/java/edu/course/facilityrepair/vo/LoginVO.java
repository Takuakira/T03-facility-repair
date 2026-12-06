package edu.course.facilityrepair.vo;

import java.time.Instant;

public record LoginVO(String token, Instant expiresAt, UserVO user) {
}
