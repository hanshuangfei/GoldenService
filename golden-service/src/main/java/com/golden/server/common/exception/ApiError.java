package com.golden.server.common.exception;

/** 对外错误结构，不包含异常堆栈、SQL、密码或令牌。 */
public record ApiError(int status, String message) { }
