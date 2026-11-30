package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.StudioResourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;

/**
 * Resource 保存请求、数据库实体和前端响应之间的转换器。
 *
 * @author lzh
 */
public final class ResourceConverter {

    private ResourceConverter() {
    }

    /**
     * 把 Resource 保存请求转换成数据库实体。
     *
     * @param req Resource 保存请求
     * @return Resource 数据库实体
     */
    public static McpResourceEntity toEntity(StudioResourceSaveReq req) {
        McpResourceEntity entity = new McpResourceEntity();
        entity.setResourceUri(req.getResourceUri());
        entity.setName(req.getName());
        entity.setDescription(req.getDescription());
        entity.setMimeType(req.getMimeType());
        entity.setObjectKey(req.getObjectKey());
        entity.setFileName(req.getFileName());
        entity.setFileSize(req.getFileSize());
        entity.setIsEnabled(req.getEnabled());
        entity.setPublishStatus(req.getPublishStatus());
        return entity;
    }

    /**
     * 把 Resource 数据库实体转换成前端响应。
     *
     * @param entity Resource 数据库实体
     * @return Resource 前端响应
     */
    public static ResourceRes toRes(McpResourceEntity entity) {
        ResourceRes res = new ResourceRes();
        res.setId(entity.getId());
        res.setResourceUri(entity.getResourceUri());
        res.setResourceName(entity.getName());
        res.setName(entity.getName());
        res.setDescription(entity.getDescription());
        res.setContentType(entity.getMimeType());
        res.setMimeType(entity.getMimeType());
        res.setObjectKey(entity.getObjectKey());
        res.setFileName(entity.getFileName());
        res.setFileSize(entity.getFileSize());
        res.setCreatorId(entity.getCreatorId());
        res.setEnabled(entity.getIsEnabled());
        res.setIsEnabled(entity.getIsEnabled());
        res.setPublishStatus(entity.getPublishStatus());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
