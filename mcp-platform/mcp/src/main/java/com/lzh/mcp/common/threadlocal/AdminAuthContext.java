package com.lzh.mcp.common.threadlocal;

import lombok.Data;

/**
 * 管理后台当前登录用户上下文。
 *
 * @author lzh
 */
@Data
public class AdminAuthContext {

    private Long userId;
    private String username;
}
