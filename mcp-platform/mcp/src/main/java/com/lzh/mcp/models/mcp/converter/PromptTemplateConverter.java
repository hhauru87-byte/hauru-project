package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;

/**
 * Prompt 保存请求、数据库实体和前端响应之间的转换器。
 *
 * @author lzh
 */
public final class PromptTemplateConverter {

    private PromptTemplateConverter() {
    }

    /**
     * 把 Prompt 保存请求转换成数据库实体。
     *
     * @param req Prompt 保存请求
     * @return Prompt 数据库实体
     */
    public static McpPromptTemplateEntity toEntity(StudioPromptSaveReq req) {
        McpPromptTemplateEntity entity = new McpPromptTemplateEntity();
        entity.setPromptName(req.getPromptName());
        entity.setTitle(req.getTitle());
        entity.setDescription(req.getDescription());
        entity.setArgumentsSchema(req.getArgumentsSchema());
        entity.setTemplateContent(req.getTemplateContent());
        entity.setLinkedToolNames(req.getLinkedToolNames());
        entity.setIsEnabled(req.getEnabled());
        entity.setPublishStatus(req.getPublishStatus());
        return entity;
    }

    /**
     * 把 Prompt 数据库实体转换成前端响应。
     *
     * @param entity Prompt 数据库实体
     * @return Prompt 前端响应
     */
    public static PromptTemplateRes toRes(McpPromptTemplateEntity entity) {
        PromptTemplateRes res = new PromptTemplateRes();
        res.setId(entity.getId());
        res.setPromptName(entity.getPromptName());
        res.setTitle(entity.getTitle());
        res.setDescription(entity.getDescription());
        res.setArgumentsSchema(entity.getArgumentsSchema());
        res.setTemplateContent(entity.getTemplateContent());
        res.setLinkedToolNames(entity.getLinkedToolNames());
        res.setCreatorId(entity.getCreatorId());
        res.setEnabled(entity.getIsEnabled());
        res.setIsEnabled(entity.getIsEnabled());
        res.setPublishStatus(entity.getPublishStatus());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
