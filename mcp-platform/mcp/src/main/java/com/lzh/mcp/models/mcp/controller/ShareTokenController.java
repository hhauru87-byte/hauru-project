package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.TokenPromptSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenResourceSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenToolSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.CursorDeeplinkRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenCreatedRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenPromptSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenResourceSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenToolSelectionRes;
import com.lzh.mcp.models.mcp.service.McpTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 分享页 Token 自助配置接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/tokens")
public class ShareTokenController {

    @Autowired
    private McpTokenService tokenService;

    /**
     * 查询当前用户的 Token 列表。
     *
     * @return Token 列表
     */
    @GetMapping
    public ApiResponse<List<TokenRes>> listTokens() {
        Long currentUserId = currentUserId();
        List<TokenRes> allList = tokenService.listTokens();
        List<TokenRes> result = new ArrayList<TokenRes>();
        for (TokenRes token : allList) {
            if (token.getUserId() != null && token.getUserId().equals(currentUserId)) {
                result.add(token);
            }
        }
        return ApiResponse.success(result);
    }

    /**
     * 当前用户创建自己的 MCP Token。
     *
     * @param req Token 保存请求
     * @return Token 创建响应
     */
    @PostMapping
    public ApiResponse<TokenCreatedRes> createToken(@RequestBody TokenSaveReq req) {
        req.setUserId(currentUserId());
        return ApiResponse.success(tokenService.createToken(req));
    }

    /**
     * 当前用户修改自己的 MCP Token。
     *
     * @param id Token ID
     * @param req Token 保存请求
     * @return Token 响应
     */
    @PutMapping("/{id}")
    public ApiResponse<TokenRes> updateToken(@PathVariable Long id, @RequestBody TokenSaveReq req) {
        req.setUserId(currentUserId());
        return ApiResponse.success(tokenService.updateToken(id, req));
    }

    /**
     * 当前用户删除自己的 MCP Token。
     *
     * @param id Token ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteToken(@PathVariable Long id) {
        tokenService.deleteOwnToken(id, currentUserId());
        return ApiResponse.success();
    }

    /**
     * 查询 Token 工具选择列表。
     *
     * @return Token 工具选择列表
     */
    @GetMapping("/selections")
    public ApiResponse<List<TokenToolSelectionRes>> listToolSelections() {
        return ApiResponse.success(tokenService.listToolSelections());
    }

    /**
     * 查询 Token Prompt 选择列表。
     *
     * @return Token Prompt 选择列表
     */
    @GetMapping("/prompt-selections")
    public ApiResponse<List<TokenPromptSelectionRes>> listPromptSelections() {
        return ApiResponse.success(tokenService.listPromptSelections());
    }

    /**
     * 查询 Token Resource 选择列表。
     *
     * @return Token Resource 选择列表
     */
    @GetMapping("/resource-selections")
    public ApiResponse<List<TokenResourceSelectionRes>> listResourceSelections() {
        return ApiResponse.success(tokenService.listResourceSelections());
    }

    /**
     * 替换 Token 工具选择。
     *
     * @param tokenId Token ID
     * @param req 工具选择请求
     * @return 操作结果
     */
    @PutMapping("/{tokenId}/selections")
    public ApiResponse<Void> replaceToolSelections(@PathVariable Long tokenId, @RequestBody TokenToolSelectionSaveReq req) {
        tokenService.replaceToolSelections(tokenId, req);
        return ApiResponse.success();
    }

    /**
     * 替换 Token Prompt 选择。
     *
     * @param tokenId Token ID
     * @param req Prompt 选择请求
     * @return 操作结果
     */
    @PutMapping("/{tokenId}/prompt-selections")
    public ApiResponse<Void> replacePromptSelections(@PathVariable Long tokenId, @RequestBody TokenPromptSelectionSaveReq req) {
        tokenService.replacePromptSelections(tokenId, req);
        return ApiResponse.success();
    }

    /**
     * 替换 Token Resource 选择。
     *
     * @param tokenId Token ID
     * @param req Resource 选择请求
     * @return 操作结果
     */
    @PutMapping("/{tokenId}/resource-selections")
    public ApiResponse<Void> replaceResourceSelections(@PathVariable Long tokenId, @RequestBody TokenResourceSelectionSaveReq req) {
        tokenService.replaceResourceSelections(tokenId, req);
        return ApiResponse.success();
    }

    /**
     * 生成 Cursor MCP 安装链接。
     *
     * @param tokenId Token ID
     * @param baseUrl 前端传入的服务地址
     * @return Cursor deeplink
     */
    @GetMapping("/{tokenId}/cursor-deeplink")
    public ApiResponse<CursorDeeplinkRes> cursorDeeplink(@PathVariable Long tokenId,
                                                         @RequestParam(required = false) String baseUrl) {
        String serverUrl = baseUrl == null || baseUrl.trim().isEmpty() ? "http://localhost:8091" : baseUrl.trim();
        String config = "{\"mcpServers\":{\"bear-mcp\":{\"url\":\"" + serverUrl + "/mcp\",\"headers\":{\"Authorization\":\"Bearer 请替换为这把Token的明文\"}}}}";
        CursorDeeplinkRes res = new CursorDeeplinkRes();
        res.setDeeplink("cursor://anysphere.cursor-deeplink/mcp/install?name=bear-mcp&config="
                + URLEncoder.encode(config, StandardCharsets.UTF_8));
        return ApiResponse.success(res);
    }

    /**
     * 获取当前登录用户 ID。
     *
     * @return 当前用户 ID
     */
    private Long currentUserId() {
        return AdminAuthThreadLocal.getCurrentUserId();
    }
}
