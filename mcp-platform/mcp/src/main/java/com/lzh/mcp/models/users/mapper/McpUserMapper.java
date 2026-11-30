package com.lzh.mcp.models.users.mapper;

import com.lzh.mcp.models.users.pojo.entity.McpUserEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * MCP 用户 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpUserMapper {

    /**
     * 查询全部用户。
     *
     * @return 用户列表
     */
    @Select("select id, username, password_hash, display_name, is_enabled, create_time, update_time from mcp_user order by id desc")
    List<McpUserEntity> selectAll();

    /**
     * 根据用户ID查询用户。
     *
     * @param id 用户ID
     * @return 用户实体
     */
    @Select("select id, username, password_hash, display_name, is_enabled, create_time, update_time from mcp_user where id = #{id}")
    McpUserEntity selectById(@Param("id") Long id);

    /**
     * 根据用户名查询用户。
     *
     * @param username 用户名
     * @return 用户实体
     */
    @Select("select id, username, password_hash, display_name, is_enabled, create_time, update_time from mcp_user where username = #{username}")
    McpUserEntity selectByUsername(@Param("username") String username);

    /**
     * 统计用户数量。
     *
     * @return 用户数量
     */
    @Select("select count(1) from mcp_user")
    Integer countAll();

    /**
     * 新增用户。
     *
     * @param entity 用户实体
     */
    @Insert("insert into mcp_user(username, password_hash, display_name, is_enabled) values(#{username}, #{passwordHash}, #{displayName}, #{isEnabled})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(McpUserEntity entity);

    /**
     * 修改用户。
     *
     * @param entity 用户实体
     */
    @Update("update mcp_user set username=#{username}, password_hash=#{passwordHash}, display_name=#{displayName}, is_enabled=#{isEnabled} where id=#{id}")
    void update(McpUserEntity entity);

    /**
     * 根据用户ID删除用户。
     *
     * @param id 用户ID
     */
    @Delete("delete from mcp_user where id = #{id}")
    void deleteById(@Param("id") Long id);
}
