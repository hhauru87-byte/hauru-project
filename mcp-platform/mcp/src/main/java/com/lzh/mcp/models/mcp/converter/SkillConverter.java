package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.StudioSkillSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpSkillEntity;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;

/**
 * Skill 保存请求、数据库实体和前端响应之间的转换器。
 *
 * @author lzh
 */
public final class SkillConverter {

    private SkillConverter() {
    }

    /**
     * 把 Skill 保存请求转换成数据库实体。
     *
     * @param req Skill 保存请求
     * @return Skill 数据库实体
     */
    public static McpSkillEntity toEntity(StudioSkillSaveReq req) {
        McpSkillEntity entity = new McpSkillEntity();
        entity.setSkillCode(req.getSkillCode());
        entity.setName(req.getName());
        entity.setDescription(req.getDescription());
        entity.setCategory(req.getCategory());
        entity.setObjectKey(req.getObjectKey());
        entity.setFileName(req.getFileName());
        entity.setFileSize(req.getFileSize());
        entity.setIsEnabled(req.getEnabled());
        entity.setPublishStatus(req.getPublishStatus());
        return entity;
    }

    /**
     * 把 Skill 数据库实体转换成前端响应。
     *
     * @param entity Skill 数据库实体
     * @return Skill 前端响应
     */
    public static StudioSkillRes toRes(McpSkillEntity entity) {
        StudioSkillRes res = new StudioSkillRes();
        res.setId(entity.getId());
        res.setSkillCode(entity.getSkillCode());
        res.setName(entity.getName());
        res.setDescription(entity.getDescription());
        res.setCategory(entity.getCategory());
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
