package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * Groovy 脚本执行结果。
 *
 * @author lzh
 */
@Data
public class GroovyScriptResult {

    private Boolean success;
    private Object result;
    private String errorMessage;
    private Long durationMs;

    /**
     * 构建成功结果。
     *
     * @param result     脚本返回值
     * @param durationMs 执行耗时
     * @return 脚本结果
     */
    public static GroovyScriptResult success(Object result, Long durationMs) {
        GroovyScriptResult scriptResult = new GroovyScriptResult();
        scriptResult.setSuccess(true);
        scriptResult.setResult(result);
        scriptResult.setDurationMs(durationMs);
        return scriptResult;
    }

    /**
     * 构建失败结果。
     *
     * @param errorMessage 错误信息
     * @param durationMs   执行耗时
     * @return 脚本结果
     */
    public static GroovyScriptResult failure(String errorMessage, Long durationMs) {
        GroovyScriptResult scriptResult = new GroovyScriptResult();
        scriptResult.setSuccess(false);
        scriptResult.setErrorMessage(errorMessage);
        scriptResult.setDurationMs(durationMs);
        return scriptResult;
    }
}
