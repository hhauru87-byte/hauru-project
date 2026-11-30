package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpUserToolSelectionEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Token 工具选择 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpUserToolSelectionMapper {

    /**
     * 查询全部 Token 工具选择。
     *
     * @return Token 工具选择列表
     */
    @Select("select id, token_id, tool_name, tool_type, is_enabled, create_time from mcp_user_tool_selection order by id desc")
    List<McpUserToolSelectionEntity> selectAll();

    /**
     * 查询某个 Token 已启用的工具名。
     *
     * @param tokenId Token ID
     * @return 工具名列表
     */
    @Select("select tool_name from mcp_user_tool_selection where token_id = #{tokenId} and is_enabled = 1")
    List<String> selectEnabledToolNamesByTokenId(@Param("tokenId") Long tokenId);

    /**
     * 判断 Token 是否选择了指定工具。
     *
     * @param tokenId  Token ID
     * @param toolName 工具名
     * @return 数量
     */
    @Select("select count(1) from mcp_user_tool_selection where token_id = #{tokenId} and tool_name = #{toolName} and is_enabled = 1")
    Integer countEnabledByTokenIdAndToolName(@Param("tokenId") Long tokenId, @Param("toolName") String toolName);

    /**
     * 删除某个 Token 的工具选择。
     *
     * @param tokenId Token ID
     */
    @Delete("delete from mcp_user_tool_selection where token_id = #{tokenId}")
    void deleteByTokenId(@Param("tokenId") Long tokenId);

    /**
     * 删除指定工具的 Token 选择关系。
     *
     * @param toolName 工具名
     */
    @Delete("delete from mcp_user_tool_selection where tool_name = #{toolName}")
    void deleteByToolName(@Param("toolName") String toolName);

    /**
     * 新增 Token 工具选择。
     *
     * @param tokenId   Token ID
     * @param toolName  工具名
     * @param toolType  工具类型
     * @param isEnabled 是否启用
     */
    @Insert("insert into mcp_user_tool_selection(token_id, tool_name, tool_type, is_enabled) values(#{tokenId}, #{toolName}, #{toolType}, #{isEnabled})")
    void insert(@Param("tokenId") Long tokenId, @Param("toolName") String toolName, @Param("toolType") String toolType, @Param("isEnabled") Integer isEnabled);
}
