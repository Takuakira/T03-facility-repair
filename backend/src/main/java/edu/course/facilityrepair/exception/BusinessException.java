package edu.course.facilityrepair.exception;

import edu.course.facilityrepair.common.ResultCode;

public class BusinessException extends RuntimeException {

    private final ResultCode code;

    public BusinessException(ResultCode code) {
        this(code, code.getMessage());
    }

    public BusinessException(ResultCode code, String message) {
        super(message);
        this.code = code;
    }

    public ResultCode getCode() {
        return code;
    }
}
