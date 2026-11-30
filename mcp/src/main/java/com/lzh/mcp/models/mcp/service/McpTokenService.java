package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.TokenPromptSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenResourceSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenToolSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.McpTokenAuthInfo;
import com.lzh.mcp.models.mcp.pojo.vo.TokenCreatedRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenPromptSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenResourceSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenToolSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;

import java.util.List;

/**
 * MCP Token 业务接口。
 *
 * @author lzh
 */
public interface McpTokenService {

    /**
     * 查询 Token 列表。
     *
     * @return Token 列表
     */
    List<TokenRes> listTokens();

    /**
     * 创建 Token。
     *
     * @param req Token 保存请求
     * @return Token 创建响应
     */
    TokenCreatedRes createToken(TokenSaveReq req);

    /**
     * 修改 Token。
     *
     * @param id  Token ID
     * @param req Token 保存请求
     * @return Token 响应
     */
    TokenRes updateToken(Long id, TokenSaveReq req);

    /**
     * 删除 Token。
     *
     * @param id Token ID
     */
    void deleteToken(Long id);

    /**
     * 删除当前用户自己的 Token。
     *
     * @param id            Token ID
     * @param currentUserId 当前登录用户 ID
     */
    void deleteOwnToken(Long id, Long currentUserId);

    /**
     * 查询 Token 工具选择列表。
     *
     * @return Token 工具选择列表
     */
    List<TokenToolSelectionRes> listToolSelections();

    /**
     * 查询某个 Token 可以选择的工具列表。
     *
     * @param tokenId Token ID
     * @return 当前后台用户可以给这把 Token 选择的工具列表
     */
    List<ToolOptionRes> listSelectableTools(Long tokenId);

    /**
     * 查询 Token Prompt 选择列表。
     *
     * @return Token Prompt 选择列表
     */
    List<TokenPromptSelectionRes> listPromptSelections();

    /**
     * 查询 Token Resource 选择列表。
     *
     * @return Token Resource 选择列表
     */
    List<TokenResourceSelectionRes> listResourceSelections();

    /**
     * 替换 Token 工具选择。
     *
     * @param tokenId Token ID
     * @param req     工具选择保存请求
     */
    void replaceToolSelections(Long tokenId, TokenToolSelectionSaveReq req);

    /**
     * 替换 Token Prompt 选择。
     *
     * @param tokenId Token ID
     * @param req     Prompt 选择保存请求
     */
    void replacePromptSelections(Long tokenId, TokenPromptSelectionSaveReq req);

    /**
     * 替换 Token Resource 选择。
     *
     * @param tokenId Token ID
     * @param req     Resource 选择保存请求
     */
    void replaceResourceSelections(Long tokenId, TokenResourceSelectionSaveReq req);

    /**
     * 校验 MCP Token。
     *
     * @param rawToken 明文 MCP Token
     * @param clientIp 客户端 IP
     * @return Token 鉴权信息，校验失败返回 null
     */
    McpTokenAuthInfo validateMcpToken(String rawToken, String clientIp);

    /**
     * 判断某个 Token 是否已选择工具。
     *
     * @param tokenId  Token ID
     * @param toolName 工具名
     * @return 是否已选择
     */
    boolean isToolSelected(Long tokenId, String toolName);
}
