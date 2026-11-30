package com.lzh.comon.apires;

import com.lzh.comon.apires.IErrorCode;

/**
 * 认证服务的自定义状态码
 *
 * @author cjc 2026/7/1
 */
public enum AuthErrorCode implements IErrorCode {
    // 自定义状态码 要有一个规范
    // 比如当前的Auth服务 所有的状态码都是以 100xx 开头
    // 前端是已经写完了 所以这边 我们使用 200 代表成功
    // 后面所有的Auth服务的状态码 都在此定义
    SUCCESS(200, "success"),
    USERNAME_NOT_EXIST(10001, "账号或密码错误"),
    PASSWORD_ERROR(10002, "账号或密码错误");

    // 定义两个属性
    private final Integer code;
    private final String message;

    AuthErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public Integer getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}