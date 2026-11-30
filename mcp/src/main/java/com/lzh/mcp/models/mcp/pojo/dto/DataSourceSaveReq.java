package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 数据源保存请求。
 *
 * @author lzh
 */
@Data
public class DataSourceSaveReq {

    private String name;
    private String datasourceKey;
    private String dbType;
    private String jdbcUrl;
    private String username;
    private String password;
    private String extraJdbcProps;
    private String description;
    private Integer publishStatus;
}
