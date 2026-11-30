package com.lzh.mcp.models.rbac.mapper;

import com.lzh.mcp.models.rbac.pojo.entity.McpRolePromptEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Prompt 权限 Mapper。
 *
 * @author lzh
 */
@Mapper
public interface McpRolePromptMapper {

    /**
     * 查询全部角色 Prompt 权限。
     *
     * @return 角色 Prompt 权限列表
     */
    @Select("select id, role_code, prompt_name, create_time from mcp_role_prompt order by id desc")
    List<McpRolePromptEntity> selectAll();

    /**
     * 根据角色编码查询 Prompt 名称。
     *
     * @param roleCodeList 角色编码列表
     * @return Prompt 名称列表
     */
    @Select({"<script>",
            "select distinct prompt_name from mcp_role_prompt",
            "where role_code in",
            "<foreach collection='roleCodeList' item='roleCode' open='(' separator=',' close=')'>",
            "#{roleCode}",
            "</foreach>",
            "</script>"})
    List<String> selectPromptNamesByRoleCodes(@Param("roleCodeList") List<String> roleCodeList);

    /**
     * 删除角色已有 Prompt 权限。
     *
     * @param roleCode 角色编码
     */
    @Delete("delete from mcp_role_prompt where role_code = #{roleCode}")
    void deleteByRoleCode(@Param("roleCode") String roleCode);

    /**
     * 删除指定 Prompt 的角色权限关系。
     *
     * @param promptName Prompt 名称
     */
    @Delete("delete from mcp_role_prompt where prompt_name = #{promptName}")
    void deleteByPromptName(@Param("promptName") String promptName);

    /**
     * 新增角色 Prompt 权限。
     *
     * @param roleCode   角色编码
     * @param promptName Prompt 名称
     */
    @Insert("insert into mcp_role_prompt(role_code, prompt_name) values(#{roleCode}, #{promptName})")
    void insert(@Param("roleCode") String roleCode, @Param("promptName") String promptName);
}
