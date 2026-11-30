package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.GroovyScriptContext;
import com.lzh.mcp.models.mcp.pojo.vo.GroovyScriptResult;

/**
 * Groovy 脚本执行服务。
 *
 * @author lzh
 */
public interface GroovyScriptExecuteService {

    /**
     * 执行动态工具脚本。
     *
     * @param script  Groovy 脚本文本
     * @param context 脚本上下文
     * @return 脚本执行结果
     */
    GroovyScriptResult execute(String script, GroovyScriptContext context);
}
