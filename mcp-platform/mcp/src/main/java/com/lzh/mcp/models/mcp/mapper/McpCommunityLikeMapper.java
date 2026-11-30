package com.lzh.mcp.models.mcp.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 社区点赞 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpCommunityLikeMapper {

    /**
     * 查询当前用户是否已点赞。
     *
     * @param userId     用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey  点赞对象键
     * @return 点赞数量
     */
    @Select("select count(1) from mcp_community_like where user_id = #{userId} and target_type = #{targetType} and target_key = #{targetKey}")
    Integer countUserLike(@Param("userId") Long userId, @Param("targetType") String targetType, @Param("targetKey") String targetKey);

    /**
     * 统计目标点赞数量。
     *
     * @param targetType 点赞对象类型
     * @param targetKey  点赞对象键
     * @return 点赞数量
     */
    @Select("select count(1) from mcp_community_like where target_type = #{targetType} and target_key = #{targetKey}")
    Integer countTargetLike(@Param("targetType") String targetType, @Param("targetKey") String targetKey);

    /**
     * 新增点赞。
     *
     * @param userId     用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey  点赞对象键
     */
    @Insert("insert ignore into mcp_community_like(target_type, target_key, user_id) values(#{targetType}, #{targetKey}, #{userId})")
    void insert(@Param("userId") Long userId, @Param("targetType") String targetType, @Param("targetKey") String targetKey);

    /**
     * 删除点赞。
     *
     * @param userId     用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey  点赞对象键
     */
    @Delete("delete from mcp_community_like where user_id = #{userId} and target_type = #{targetType} and target_key = #{targetKey}")
    void delete(@Param("userId") Long userId, @Param("targetType") String targetType, @Param("targetKey") String targetKey);

    /**
     * 删除目标对象的全部点赞记录。
     *
     * @param targetType 点赞对象类型
     * @param targetKey  点赞对象键
     */
    @Delete("delete from mcp_community_like where target_type = #{targetType} and target_key = #{targetKey}")
    void deleteByTarget(@Param("targetType") String targetType, @Param("targetKey") String targetKey);
}
