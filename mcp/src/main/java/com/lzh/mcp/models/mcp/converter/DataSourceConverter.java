package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.DataSourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDataSourceEntity;
import com.lzh.mcp.models.mcp.pojo.vo.DataSourceRes;

/**
 * 数据源保存请求、数据库实体和前端响应之间的转换器。
 *
 * @author lzh
 */
public final class DataSourceConverter {

    private DataSourceConverter() {
    }

    /**
     * 把数据源保存请求转换成数据库实体。
     *
     * @param req 数据源保存请求
     * @return 数据源数据库实体
     */
    public static McpDataSourceEntity toEntity(DataSourceSaveReq req) {
        McpDataSourceEntity entity = new McpDataSourceEntity();
        entity.setName(req.getName());
        entity.setDatasourceKey(req.getDatasourceKey());
        entity.setDbType(req.getDbType());
        entity.setJdbcUrl(req.getJdbcUrl());
        entity.setUsername(req.getUsername());
        entity.setExtraJdbcProps(req.getExtraJdbcProps());
        entity.setDescription(req.getDescription());
        entity.setPublishStatus(req.getPublishStatus());
        return entity;
    }

    /**
     * 把数据源数据库实体转换成前端响应。
     *
     * @param entity 数据源数据库实体
     * @return 数据源前端响应
     */
    public static DataSourceRes toRes(McpDataSourceEntity entity) {
        DataSourceRes res = new DataSourceRes();
        res.setId(entity.getId());
        res.setName(entity.getName());
        res.setDatasourceKey(entity.getDatasourceKey());
        res.setDbType(entity.getDbType());
        res.setJdbcUrl(entity.getJdbcUrl());
        res.setUsername(entity.getUsername());
        res.setPasswordSet(entity.getPasswordEncrypted() != null
                && !entity.getPasswordEncrypted().trim().isEmpty());
        res.setExtraJdbcProps(entity.getExtraJdbcProps());
        res.setDescription(entity.getDescription());
        res.setPublishStatus(entity.getPublishStatus());
        res.setLastOperatorId(entity.getLastOperatorId());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
