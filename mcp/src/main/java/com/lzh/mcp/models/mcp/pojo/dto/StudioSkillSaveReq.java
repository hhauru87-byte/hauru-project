package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 创作空间 Skill 保存请求。
 *
 * @author lzh
 */
@Data
public class StudioSkillSaveReq {

    private String skillCode;
    private String name;
    private String description;
    private String category;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private Integer enabled;
    private Integer publishStatus;
}
