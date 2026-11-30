package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.models.mcp.pojo.dto.TokenPromptSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenResourceSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenToolSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.TokenCreatedRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenPromptSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenResourceSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenToolSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;
import com.lzh.mcp.models.mcp.service.McpTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台 MCP Token 接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin")
public class AdminTokenController {

    @Autowired
    private McpTokenService tokenService;

    /**
     * 查询 Token 列表。
     *
     * @return Token 列表
     */
    @GetMapping("/tokens")
    public ApiResponse<List<TokenRes>> listTokens() {
        return ApiResponse.success(tokenService.listTokens());
    }

    /**
     * 创建 Token。
     *
     * @param req Token 保存请求
     * @return Token 创建响应
     */
    @PostMapping("/tokens")
    public ApiResponse<TokenCreatedRes> createToken(@RequestBody TokenSaveReq req) {
        return ApiResponse.success(tokenService.createToken(req));
    }

    /**
     * 修改 Token。
     *
     * @param id  Token ID
     * @param req Token 保存请求
     * @return Token 响应
     */
    @PutMapping("/tokens/{id}")
    public ApiResponse<TokenRes> updateToken(@PathVariable Long id, @RequestBody TokenSaveReq req) {
        return ApiResponse.success(tokenService.updateToken(id, req));
    }

    /**
     * 删除 Token。
     *
     * @param id Token ID
     * @return 操作结果
     */
    @DeleteMapping("/tokens/{id}")
    public ApiResponse<Void> deleteToken(@PathVariable Long id) {
        tokenService.deleteToken(id);
        return ApiResponse.success();
    }

    /**
     * 查询 Token 工具选择列表。
     *
     * @return Token 工具选择列表
     */
    @GetMapping("/token-selections")
    public ApiResponse<List<TokenToolSelectionRes>> listTokenSelections() {
        return ApiResponse.success(tokenService.listToolSelections());
    }

    /**
     * 查询某个 Token 可以选择的工具列表。
     *
     * @param tokenId Token ID
     * @return 当前后台用户可以给这把 Token 选择的工具列表
     */
    @GetMapping("/tokens/{tokenId}/tool-options")
    public ApiResponse<List<ToolOptionRes>> listSelectableTools(@PathVariable Long tokenId) {
        return ApiResponse.success(tokenService.listSelectableTools(tokenId));
    }

    /**
     * 查询 Token Prompt 选择列表。
     *
     * @return Token Prompt 选择列表
     */
    @GetMapping("/token-prompt-selections")
    public ApiResponse<List<TokenPromptSelectionRes>> listTokenPromptSelections() {
        return ApiResponse.success(tokenService.listPromptSelections());
    }

    /**
     * 查询 Token Resource 选择列表。
     *
     * @return Token Resource 选择列表
     */
    @GetMapping("/token-resource-selections")
    public ApiResponse<List<TokenResourceSelectionRes>> listTokenResourceSelections() {
        return ApiResponse.success(tokenService.listResourceSelections());
    }

    /**
     * 替换 Token 工具选择。
     *
     * @param tokenId Token ID
     * @param req     工具选择保存请求
     * @return 操作结果
     */
    @PutMapping("/tokens/{tokenId}/selections")
    public ApiResponse<Void> replaceToolSelections(@PathVariable Long tokenId, @RequestBody TokenToolSelectionSaveReq req) {
        tokenService.replaceToolSelections(tokenId, req);
        return ApiResponse.success();
    }

    /**
     * 替换 Token Prompt 选择。
     *
     * @param tokenId Token ID
     * @param req     Prompt 选择保存请求
     * @return 操作结果
     */
    @PutMapping("/tokens/{tokenId}/prompt-selections")
    public ApiResponse<Void> replacePromptSelections(@PathVariable Long tokenId, @RequestBody TokenPromptSelectionSaveReq req) {
        tokenService.replacePromptSelections(tokenId, req);
        return ApiResponse.success();
    }

    /**
     * 替换 Token Resource 选择。
     *
     * @param tokenId Token ID
     * @param req     Resource 选择保存请求
     * @return 操作结果
     */
    @PutMapping("/tokens/{tokenId}/resource-selections")
    public ApiResponse<Void> replaceResourceSelections(@PathVariable Long tokenId, @RequestBody TokenResourceSelectionSaveReq req) {
        tokenService.replaceResourceSelections(tokenId, req);
        return ApiResponse.success();
    }
}
