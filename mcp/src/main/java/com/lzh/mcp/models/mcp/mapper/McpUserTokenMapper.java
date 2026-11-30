package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpUserTokenEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Date;
import java.util.List;

/**
 * MCP Token Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpUserTokenMapper {

    /**
     * 查询全部 Token。
     *
     * @return Token 列表
     */
    @Select("select id, user_id, token_name, token_hash, token_prefix, permissions, expire_time, last_used_time, last_used_ip, is_active, create_time, update_time from mcp_user_token order by id desc")
    List<McpUserTokenEntity> selectAll();

    /**
     * 根据 Token ID 查询 Token。
     *
     * @param id Token ID
     * @return Token 实体
     */
    @Select("select id, user_id, token_name, token_hash, token_prefix, permissions, expire_time, last_used_time, last_used_ip, is_active, create_time, update_time from mcp_user_token where id = #{id}")
    McpUserTokenEntity selectById(@Param("id") Long id);

    /**
     * 根据用户ID查询 Token。
     *
     * @param userId 用户ID
     * @return Token 列表
     */
    @Select("select id, user_id, token_name, token_hash, token_prefix, permissions, expire_time, last_used_time, last_used_ip, is_active, create_time, update_time from mcp_user_token where user_id = #{userId}")
    List<McpUserTokenEntity> selectByUserId(@Param("userId") Long userId);

    /**
     * 统计指定用户启用 Token 数量。
     *
     * @param userId 用户ID
     * @return 启用 Token 数量
     */
    @Select("select count(1) from mcp_user_token where user_id = #{userId} and is_active = 1")
    Integer countActiveByUserId(@Param("userId") Long userId);

    /**
     * 根据 Token 哈希查询 Token。
     *
     * @param tokenHash Token 哈希
     * @return Token 实体
     */
    @Select("select id, user_id, token_name, token_hash, token_prefix, permissions, expire_time, last_used_time, last_used_ip, is_active, create_time, update_time from mcp_user_token where token_hash = #{tokenHash}")
    McpUserTokenEntity selectByTokenHash(@Param("tokenHash") String tokenHash);

    /**
     * 统计启用 Token 数量。
     *
     * @return 启用 Token 数量
     */
    @Select("select count(1) from mcp_user_token where is_active = 1")
    Integer countActive();

    /**
     * 新增 Token。
     *
     * @param entity Token 实体
     */
    @Insert("insert into mcp_user_token(user_id, token_name, token_hash, token_prefix, permissions, expire_time, is_active) values(#{userId}, #{tokenName}, #{tokenHash}, #{tokenPrefix}, #{permissions}, #{expireTime}, #{isActive})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(McpUserTokenEntity entity);

    /**
     * 修改 Token 基础信息。
     *
     * @param entity Token 实体
     */
    @Update("update mcp_user_token set user_id=#{userId}, token_name=#{tokenName}, permissions=#{permissions}, expire_time=#{expireTime}, is_active=#{isActive} where id=#{id}")
    void update(McpUserTokenEntity entity);

    /**
     * 更新 Token 最后使用信息。
     *
     * @param id           Token ID
     * @param lastUsedTime 最后使用时间
     * @param lastUsedIp   最后使用 IP
     */
    @Update("update mcp_user_token set last_used_time=#{lastUsedTime}, last_used_ip=#{lastUsedIp} where id=#{id}")
    void updateLastUsed(@Param("id") Long id, @Param("lastUsedTime") Date lastUsedTime, @Param("lastUsedIp") String lastUsedIp);

    /**
     * 根据 Token ID 删除 Token。
     *
     * @param id Token ID
     */
    @Delete("delete from mcp_user_token where id = #{id}")
    void deleteById(@Param("id") Long id);
}
