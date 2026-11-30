package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.DataSourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.DataSourceRes;

import java.util.List;

/**
 * 数据源配置业务接口。
 *
 * @author lzh
 */
public interface DataSourceService {

    /**
     * 查询数据源列表。
     *
     * @return 数据源列表
     */
    List<DataSourceRes> listDataSources();

    /**
     * 创建数据源。
     *
     * @param currentUserId 当前登录用户 ID
     * @param req           数据源保存请求
     * @return 数据源响应
     */
    DataSourceRes createDataSource(Long currentUserId, DataSourceSaveReq req);

    /**
     * 修改数据源。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            数据源 ID
     * @param req           数据源保存请求
     * @return 数据源响应
     */
    DataSourceRes updateDataSource(Long currentUserId, Long id, DataSourceSaveReq req);

    /**
     * 删除数据源。
     *
     * @param id 数据源 ID
     */
    void deleteDataSource(Long id);

    /**
     * 测试未保存的数据源连接。
     *
     * @param req 数据源保存请求
     */
    void testTemporaryConnection(DataSourceSaveReq req);

    /**
     * 测试已保存的数据源连接。
     *
     * @param id  数据源 ID
     * @param req 数据源保存请求
     */
    void testSavedConnection(Long id, DataSourceSaveReq req);
}
