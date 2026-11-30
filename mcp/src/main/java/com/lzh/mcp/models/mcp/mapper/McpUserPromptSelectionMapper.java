package com.lzh.mcp.models.mcp.mapper;

import com.lzh.mcp.models.mcp.pojo.entity.McpUserPromptSelectionEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Token Prompt 选择 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpUserPromptSelectionMapper {

    /**
     * 查询全部 Token Prompt 选择。
     *
     * @return Token Prompt 选择列表
     */
    @Select("select id, token_id, prompt_name, is_enabled, create_time from mcp_user_prompt_selection order by id desc")
    List<McpUserPromptSelectionEntity> selectAll();

    /**
     * 查询某个 Token 已启用的 Prompt 名称。
     *
     * @param tokenId Token ID
     * @return Prompt 名称列表
     */
    @Select("select prompt_name from mcp_user_prompt_selection where token_id = #{tokenId} and is_enabled = 1")
    List<String> selectEnabledPromptNamesByTokenId(@Param("tokenId") Long tokenId);

    /**
     * 删除某个 Token 的 Prompt 选择。
     *
     * @param tokenId Token ID
     */
    @Delete("delete from mcp_user_prompt_selection where token_id = #{tokenId}")
    void deleteByTokenId(@Param("tokenId") Long tokenId);

    /**
     * 删除指定 Prompt 的 Token 选择关系。
     *
     * @param promptName Prompt 名称
     */
    @Delete("delete from mcp_user_prompt_selection where prompt_name = #{promptName}")
    void deleteByPromptName(@Param("promptName") String promptName);

    /**
     * 新增 Token Prompt 选择。
     *
     * @param tokenId    Token ID
     * @param promptName Prompt 名称
     * @param isEnabled  是否启用
     */
    @Insert("insert into mcp_user_prompt_selection(token_id, prompt_name, is_enabled) values(#{tokenId}, #{promptName}, #{isEnabled})")
    void insert(@Param("tokenId") Long tokenId, @Param("promptName") String promptName, @Param("isEnabled") Integer isEnabled);
}
