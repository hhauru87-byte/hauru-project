package com.lzh.mcp.models.mcp.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 外部数据源配置实体，对应 mcp_data_source 表。
 *
 * @author lzh
 */
@Data
public class McpDataSourceEntity {

    private Long id;
    private String name;
    private String datasourceKey;
    private String dbType;
    private String jdbcUrl;
    private String username;
    private String passwordEncrypted;
    private String extraJdbcProps;
    private String description;
    private Integer publishStatus;
    private Long lastOperatorId;
    private Date createTime;
    private Date updateTime;
}
