package edu.course.facilityrepair.exception;

import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.common.ResultCode;
import jakarta.validation.ConstraintViolationException;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(BusinessException exception) {
        ResultCode code = exception.getCode();
        return ResponseEntity.status(code.getStatus()).body(Result.error(code.name(), exception.getMessage()));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Result<Void>> handleApiException(ApiException exception) {
        return ResponseEntity.status(exception.status()).body(Result.error(exception.code(), exception.getMessage()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation() {
        ResultCode code = ResultCode.VALIDATION_ERROR;
        return ResponseEntity.status(code.getStatus()).body(Result.error(code.name(), code.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpectedException(Exception exception) {
        logInternalError(exception);
        ResultCode code = ResultCode.INTERNAL_ERROR;
        return ResponseEntity.status(code.getStatus()).body(Result.error(code.name(), code.getMessage()));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ResultCode code = switch (status.value()) {
            case 401 -> ResultCode.UNAUTHORIZED;
            case 403 -> ResultCode.FORBIDDEN;
            case 404 -> ResultCode.NOT_FOUND;
            default -> status.is5xxServerError() ? ResultCode.INTERNAL_ERROR : ResultCode.VALIDATION_ERROR;
        };
        if (code == ResultCode.INTERNAL_ERROR) {
            logInternalError(exception);
        }

        // 保留 Spring MVC 的 HTTP 状态码和响应头，统一响应体。
        Result<Void> result = Result.error(code.name(), code.getMessage());
        return super.handleExceptionInternal(exception, result, headers, status, request);
    }

    private void logInternalError(Exception exception) {
        StackTraceElement location = Arrays.stream(exception.getStackTrace()).findFirst().orElse(null);
        LOG.error("请求处理失败，异常类型={}，位置={}", exception.getClass().getName(), location);
    }
}
