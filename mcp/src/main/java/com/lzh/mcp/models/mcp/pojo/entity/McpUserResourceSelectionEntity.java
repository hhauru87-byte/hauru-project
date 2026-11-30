package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * Token Resource 选择实体，对应 mcp_user_resource_selection 表。
 *
 * @author lzh
 */
@Data
public class McpUserResourceSelectionEntity {

    private Long id;
    private Long tokenId;
    private String resourceUri;
    private Integer isEnabled;
    private Date createTime;
}
