package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

import java.util.Date;

/**
 * 数据源列表响应。
 *
 * @author lzh
 */
@Data
public class DataSourceRes {

    private Long id;
    private String name;
    private String datasourceKey;
    private String dbType;
    private String jdbcUrl;
    private String username;
    private Boolean passwordSet;
    private String extraJdbcProps;
    private String description;
    private Integer publishStatus;
    private Long lastOperatorId;
    private Date createTime;
    private Date updateTime;
}
