package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.CommunityLikeReq;
import com.lzh.mcp.models.mcp.pojo.vo.CommunityLikeRes;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;

import java.util.List;

/**
 * 分享社区业务接口。
 *
 * @author lzh
 */
public interface ShareCommunityService {

    /**
     * 查询社区公开的 Skill。
     *
     * @param currentUserId 当前用户 ID，未登录时可以为空
     * @return 公开 Skill 列表及当前用户的点赞状态
     */
    List<StudioSkillRes> listPublicSkills(Long currentUserId);

    /**
     * 查询社区公开的动态工具。
     *
     * @param currentUserId 当前用户 ID，未登录时可以为空
     * @return 公开动态工具列表及当前用户的点赞状态
     */
    List<DynamicToolRes> listPublicTools(Long currentUserId);

    /**
     * 查询社区展示的内置工具。
     *
     * @param currentUserId 当前用户 ID，未登录时可以为空
     * @return 内置工具列表及当前用户的点赞状态
     */
    List<ToolOptionRes> listBuiltinTools(Long currentUserId);

    /**
     * 查询社区公开的 Prompt。
     *
     * @param currentUserId 当前用户 ID，未登录时可以为空
     * @return 公开 Prompt 列表及当前用户的点赞状态
     */
    List<PromptTemplateRes> listPublicPrompts(Long currentUserId);

    /**
     * 查询社区公开的 Resource。
     *
     * @param currentUserId 当前用户 ID，未登录时可以为空
     * @return 公开 Resource 列表及当前用户的点赞状态
     */
    List<ResourceRes> listPublicResources(Long currentUserId);

    /**
     * 查询社区公开的 API 配置。
     *
     * @param currentUserId 当前用户 ID，未登录时可以为空
     * @return 公开 API 配置列表及当前用户的点赞状态
     */
    List<StudioApiRes> listPublicApis(Long currentUserId);

    /**
     * 切换当前用户对指定社区能力的点赞状态。
     *
     * @param currentUserId 当前用户 ID
     * @param req 点赞对象信息
     * @return 最新点赞状态和点赞数量
     */
    CommunityLikeRes toggleLike(Long currentUserId, CommunityLikeReq req);
}
