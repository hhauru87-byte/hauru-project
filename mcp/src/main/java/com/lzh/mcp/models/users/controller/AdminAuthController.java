package com.lzh.mcp.models.users.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.models.users.pojo.dto.LoginReq;
import com.lzh.mcp.models.users.pojo.vo.LoginRes;
import com.lzh.mcp.models.users.service.McpUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台登录接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    @Autowired
    private McpUserService userService;

    /**
     * 管理后台登录。
     *
     * @param req 登录请求
     * @return 登录响应，包含后台 JWT 和用户基础信息
     */
    @PostMapping("/login")
    public ApiResponse<LoginRes> login(@Valid @RequestBody LoginReq req) {
        return ApiResponse.success(userService.login(req));
    }
}
