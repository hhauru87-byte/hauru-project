package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * Skill 创作空间响应。
 *
 * @author lzh
 */
@Data
public class StudioSkillRes {

    private Long id;
    private String skillCode;
    private String name;
    private String description;
    private String category;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private Long creatorId;
    private Integer enabled;
    private Integer isEnabled;
    private Integer publishStatus;
    private Integer likeCount;
    private Boolean liked;
    private String likeTargetType;
    private String likeTargetKey;
    private Date createTime;
    private Date updateTime;
}
