package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.StudioToolSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolRes;

/**
 * 动态工具保存请求、数据库实体和前端响应之间的转换器。
 *
 * @author lzh
 */
public final class DynamicToolConverter {

    private DynamicToolConverter() {
    }

    /**
     * 把动态工具保存请求转换成数据库实体。
     *
     * @param req 动态工具保存请求
     * @return 动态工具数据库实体
     */
    public static McpDynamicToolEntity toEntity(StudioToolSaveReq req) {
        McpDynamicToolEntity entity = new McpDynamicToolEntity();
        entity.setToolName(req.getToolName());
        entity.setToolDescription(req.getToolDescription());
        entity.setInputSchema(req.getInputSchema());
        entity.setGroovyScript(req.getGroovyScript());
        entity.setLinkedRequestKeys(req.getLinkedRequestKeys());
        entity.setLinkedDataSourceIds(req.getLinkedDataSourceIds());
        entity.setIsEnabled(req.getEnabled());
        entity.setPublishStatus(req.getPublishStatus());
        return entity;
    }

    /**
     * 把动态工具数据库实体转换成创作空间响应。
     *
     * @param entity 动态工具数据库实体
     * @return 创作空间动态工具响应
     */
    public static StudioToolRes toStudioRes(McpDynamicToolEntity entity) {
        StudioToolRes res = new StudioToolRes();
        res.setId(entity.getId());
        res.setToolName(entity.getToolName());
        res.setToolDescription(entity.getToolDescription());
        res.setInputSchema(entity.getInputSchema());
        res.setGroovyScript(entity.getGroovyScript());
        res.setLinkedRequestKeys(entity.getLinkedRequestKeys());
        res.setLinkedDataSourceIds(entity.getLinkedDataSourceIds());
        res.setCreatorId(entity.getCreatorId());
        res.setEnabled(entity.getIsEnabled());
        res.setPublishStatus(entity.getPublishStatus());
        return res;
    }

    /**
     * 把动态工具数据库实体转换成社区响应。
     *
     * @param entity 动态工具数据库实体
     * @return 社区动态工具响应
     */
    public static DynamicToolRes toCommunityRes(McpDynamicToolEntity entity) {
        DynamicToolRes res = new DynamicToolRes();
        res.setId(entity.getId());
        res.setToolName(entity.getToolName());
        res.setToolDescription(entity.getToolDescription());
        res.setInputSchema(entity.getInputSchema());
        res.setGroovyScript(entity.getGroovyScript());
        res.setLinkedRequestKeys(entity.getLinkedRequestKeys());
        res.setLinkedDataSourceIds(entity.getLinkedDataSourceIds());
        res.setEnabled(entity.getIsEnabled());
        res.setIsEnabled(entity.getIsEnabled());
        res.setPublishStatus(entity.getPublishStatus());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
