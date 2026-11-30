package com.lzh.comon.config;

/**
 * 可动态读取的系统配置项定义。
 *
 * @param key          数据库 sys_config.k
 * @param defaultValue 数据库未配置或配置错误时使用的安全默认值
 * @param type         目标 Java 类型
 */
public record SystemConfigItem<T>(String key, T defaultValue, Class<T> type) {
}
