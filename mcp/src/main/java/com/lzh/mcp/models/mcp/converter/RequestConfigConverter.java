package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.StudioApiSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;

/**
 * API 保存请求、数据库实体和前端响应之间的转换器。
 *
 * @author lzh
 */
public final class RequestConfigConverter {

    private RequestConfigConverter() {
    }

    /**
     * 把 API 保存请求转换成数据库实体。
     *
     * @param req API 保存请求
     * @return API 数据库实体
     */
    public static McpRequestConfigEntity toEntity(StudioApiSaveReq req) {
        McpRequestConfigEntity entity = new McpRequestConfigEntity();
        entity.setRequestId(req.getRequestId());
        entity.setConfigKey(req.getConfigKey());
        entity.setName(req.getName());
        entity.setType(req.getType());
        entity.setMethod(req.getMethod());
        entity.setUrl(req.getUrl());
        entity.setHeaders(req.getHeaders());
        entity.setBodyTemplate(req.getBodyTemplate());
        entity.setParamsDefault(req.getParamsDefault());
        entity.setConnectTimeoutMs(req.getConnectTimeoutMs());
        entity.setReadTimeoutMs(req.getReadTimeoutMs());
        entity.setServiceName(req.getServiceName());
        entity.setMethodName(req.getMethodName());
        entity.setArgsSchema(req.getArgsSchema());
        entity.setIsEnabled(req.getIsEnabled());
        entity.setRateLimitPerMinute(req.getRateLimitPerMinute());
        entity.setPublishStatus(req.getPublishStatus());
        entity.setDescription(req.getDescription());
        entity.setCategory(req.getCategory());
        return entity;
    }

    /**
     * 把 API 数据库实体转换成前端响应。
     *
     * @param entity API 数据库实体
     * @return API 前端响应
     */
    public static StudioApiRes toRes(McpRequestConfigEntity entity) {
        StudioApiRes res = new StudioApiRes();
        res.setId(entity.getId());
        res.setRequestId(entity.getRequestId());
        res.setConfigKey(entity.getConfigKey());
        res.setName(entity.getName());
        res.setType(entity.getType());
        res.setMethod(entity.getMethod());
        res.setUrl(entity.getUrl());
        res.setHeaders(entity.getHeaders());
        res.setBodyTemplate(entity.getBodyTemplate());
        res.setParamsDefault(entity.getParamsDefault());
        res.setConnectTimeoutMs(entity.getConnectTimeoutMs());
        res.setReadTimeoutMs(entity.getReadTimeoutMs());
        res.setServiceName(entity.getServiceName());
        res.setMethodName(entity.getMethodName());
        res.setArgsSchema(entity.getArgsSchema());
        res.setCreatorId(entity.getCreatorId());
        res.setIsEnabled(entity.getIsEnabled());
        res.setRateLimitPerMinute(entity.getRateLimitPerMinute());
        res.setPublishStatus(entity.getPublishStatus());
        res.setDescription(entity.getDescription());
        res.setCategory(entity.getCategory());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }

    /**
     * 把 API 数据库实体转换成社区响应。
     *
     * 社区接口只返回原有公开字段，不额外暴露内部服务调用配置。
     *
     * @param entity API 数据库实体
     * @return API 社区响应
     */
    public static StudioApiRes toCommunityRes(McpRequestConfigEntity entity) {
        StudioApiRes res = new StudioApiRes();
        res.setId(entity.getId());
        res.setRequestId(entity.getRequestId());
        res.setConfigKey(entity.getConfigKey());
        res.setName(entity.getName());
        res.setType(entity.getType());
        res.setMethod(entity.getMethod());
        res.setUrl(entity.getUrl());
        res.setHeaders(entity.getHeaders());
        res.setBodyTemplate(entity.getBodyTemplate());
        res.setParamsDefault(entity.getParamsDefault());
        res.setConnectTimeoutMs(entity.getConnectTimeoutMs());
        res.setReadTimeoutMs(entity.getReadTimeoutMs());
        res.setCreatorId(entity.getCreatorId());
        res.setIsEnabled(entity.getIsEnabled());
        res.setRateLimitPerMinute(entity.getRateLimitPerMinute());
        res.setPublishStatus(entity.getPublishStatus());
        res.setDescription(entity.getDescription());
        res.setCategory(entity.getCategory());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
