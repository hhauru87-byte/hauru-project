package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;

import java.util.Map;

/**
 * API 请求配置执行服务。
 *
 * @author lzh
 */
public interface RequestConfigExecuteService {

    /**
     * 根据配置 Key 执行已保存的 API 配置。
     *
     * @param configKey API 配置 Key
     * @param params    本次运行参数
     * @return API 调用结果
     */
    Object execute(String configKey, Map<String, Object> params);

    /**
     * 执行一份未保存或已读取的临时 API 配置。
     *
     * @param entity API 配置实体
     * @param params 本次运行参数
     * @return API 调用结果
     */
    Object executeTemporary(McpRequestConfigEntity entity, Map<String, Object> params);
}
