package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Groovy 脚本执行上下文。
 *
 * @author lzh
 */
@Data
public class GroovyScriptContext {
    // 这些属性可以不可以随便写 ?? 有没有什么依据呢
    // 这些属性的名称 和 这些属性的个数 都是我们自己定义的 和 Groovy 的框架是没有任何关系的
    // 但是要根据 我们自己编写的 Groovy 的脚本内容去定义 因为 Groovy 脚本内容中有需要我们进行替换的东西
    // 那么那些需要进行替换的东西 都需要在这边进行定义
    private Map<String, Object> params;
    private Long userId;
    private String userName;
    private String toolName;
    private List<String> linkedRequestKeyList;
    private List<Long> linkedDataSourceIdList;
    private Long timeoutMs;
}
