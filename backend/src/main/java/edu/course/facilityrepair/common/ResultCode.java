package edu.course.facilityrepair.common;

import org.springframework.http.HttpStatus;

public enum ResultCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "请求参数不合法"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "登录凭证无效或已过期"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "当前角色无权执行此操作"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "记录不存在"),
    DUPLICATE_REQUEST(HttpStatus.CONFLICT, "请勿重复提交"),
    DUPLICATE_KEY(HttpStatus.CONFLICT, "唯一字段已存在"),
    INVALID_TRANSITION(HttpStatus.CONFLICT, "当前工单状态不允许此操作"),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "工单已更新，请刷新后重试"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "服务器处理请求失败");

    private final HttpStatus status;
    private final String message;

    ResultCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
