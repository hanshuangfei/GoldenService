package com.golden.server.common.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataAccessException;

// @RestControllerAdvice 为所有Controller提供异常处理，返回值直接作为响应正文。
@RestControllerAdvice
public class ApiExceptionHandler {
    // @ExceptionHandler 指定此方法处理哪类异常。
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> business(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(new ApiError(
                ex.getStatusCode().value(), ex.getReason() == null ? "请求失败" : ex.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex) {
        // 只返回规则提示，不返回rejectedValue，避免泄露密码。
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage()).findFirst().orElse("参数不合法");
        return ResponseEntity.badRequest().body(new ApiError(400, message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> malformedJson() {
        return ResponseEntity.badRequest().body(new ApiError(400, "请求JSON格式不正确"));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> database() {
        return ResponseEntity.status(503).body(new ApiError(503, "数据库操作暂时不可用，请检查服务端配置和表结构"));
    }
}
