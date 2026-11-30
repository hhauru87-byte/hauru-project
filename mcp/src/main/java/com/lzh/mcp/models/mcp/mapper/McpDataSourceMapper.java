package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpDataSourceEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 外部数据源配置 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpDataSourceMapper {

    /**
     * 查询全部数据源配置。
     *
     * @return 数据源配置列表
     */
    @Select("select id, name, datasource_key, db_type, jdbc_url, username, password_encrypted, extra_jdbc_props, description, publish_status, last_operator_id, create_time, update_time from mcp_data_source order by id desc")
    List<McpDataSourceEntity> selectAll();

    /**
     * 查询全部已发布数据源。
     *
     * @return 已发布数据源列表
     */
    @Select("select id, name, datasource_key, db_type, description, publish_status from mcp_data_source where publish_status = 1 order by id")
    List<McpDataSourceEntity> selectPublished();

    /**
     * 根据 ID 查询数据源配置。
     *
     * @param id 数据源 ID
     * @return 数据源配置
     */
    @Select("select id, name, datasource_key, db_type, jdbc_url, username, password_encrypted, extra_jdbc_props, description, publish_status, last_operator_id, create_time, update_time from mcp_data_source where id = #{id}")
    McpDataSourceEntity selectById(@Param("id") Long id);

    /**
     * 根据数据源 Key 查询配置。
     *
     * @param datasourceKey 数据源 Key
     * @return 数据源配置
     */
    @Select("select id, name, datasource_key, db_type, jdbc_url, username, password_encrypted, extra_jdbc_props, description, publish_status, last_operator_id, create_time, update_time from mcp_data_source where datasource_key = #{datasourceKey}")
    McpDataSourceEntity selectByDatasourceKey(@Param("datasourceKey") String datasourceKey);

    /**
     * 新增数据源配置。
     *
     * @param entity 数据源配置
     * @return 影响行数
     */
    @Insert("insert into mcp_data_source(name, datasource_key, db_type, jdbc_url, username, password_encrypted, extra_jdbc_props, description, publish_status, last_operator_id) values(#{name}, #{datasourceKey}, #{dbType}, #{jdbcUrl}, #{username}, #{passwordEncrypted}, #{extraJdbcProps}, #{description}, #{publishStatus}, #{lastOperatorId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(McpDataSourceEntity entity);

    /**
     * 修改数据源配置。
     *
     * @param entity 数据源配置
     * @return 影响行数
     */
    @Update("update mcp_data_source set name = #{name}, datasource_key = #{datasourceKey}, db_type = #{dbType}, jdbc_url = #{jdbcUrl}, username = #{username}, password_encrypted = #{passwordEncrypted}, extra_jdbc_props = #{extraJdbcProps}, description = #{description}, publish_status = #{publishStatus}, last_operator_id = #{lastOperatorId} where id = #{id}")
    int update(McpDataSourceEntity entity);

    /**
     * 根据 ID 删除数据源配置。
     *
     * @param id 数据源 ID
     * @return 影响行数
     */
    @Delete("delete from mcp_data_source where id = #{id}")
    int deleteById(@Param("id") Long id);
}
