package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.ApiException;
import edu.course.facilityrepair.common.Result;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@Order(Ordered.LOWEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {FacilityController.class, WorkOrderQueryController.class, StatisticsController.class})
public class QueryApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Result<Void>> businessError(ApiException error) {
        return ResponseEntity.status(error.status()).body(Result.error(error.code(), error.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            TypeMismatchException.class, HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    ResponseEntity<Result<Void>> invalidRequest() {
        return ResponseEntity.badRequest().body(Result.error("VALIDATION_ERROR", "请检查请求参数"));
    }
}
