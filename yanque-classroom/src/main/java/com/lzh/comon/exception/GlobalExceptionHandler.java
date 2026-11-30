package com.lzh.comon.exception;

import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.apires.CommonCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理：把 Java 异常统一转换为前端可以识别的 ApiResponse。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理主动抛出的业务异常，例如用户不存在、用户名重复等。
     */
    @ExceptionHandler(BusinessException.class)
    public ApiResponse<Void> handleBusinessException(BusinessException e) {
        log.error("业务异常：{}", e.getMessage());
        return ApiResponse.fail(e.getCode(), e.getMessage());
    }

    /**
     * 处理 @Valid 参数校验失败。
     *
     * <p>优先返回第一个字段的具体错误信息，例如“用户名不能为空”。
     */
    @ExceptionHandler(BindException.class)
    public ApiResponse<Void> handleBindException(BindException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError == null
                ? CommonCode.PARAM_VALID_FAILED.getMessage()
                : fieldError.getDefaultMessage();
        return ApiResponse.fail(CommonCode.PARAM_VALID_FAILED.getCode(), message);
    }

    /**
     * Redis 无法连接或处于持久化保护状态时返回明确错误，避免前端只看到系统异常。
     */
    @ExceptionHandler(RedisConnectionFailureException.class)
    public ApiResponse<Void> handleRedisConnectionFailure(
            RedisConnectionFailureException exception) {
        log.error("Redis 服务不可用", exception);
        return ApiResponse.fail(CommonCode.CACHE_SERVICE_UNAVAILABLE);
    }

    /**
     * 兜底处理未预料到的系统异常，避免把堆栈和内部细节暴露给前端。
     */
    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return ApiResponse.fail(CommonCode.FAIL);
    }
}
