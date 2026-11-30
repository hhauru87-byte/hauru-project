package com.lzh.mcp.models.mcp.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MCP 计算器工具。
 *
 * @author lzh
 */
@Component
public class CalculatorTools {

    /**
     * 执行基础四则运算。
     *
     * @param left     左操作数
     * @param right    右操作数
     * @param operator 操作符，支持 add、subtract、multiply、divide
     * @return 计算结果
     */
    @Tool(name = "calculate", description = "执行基础四则运算。operator 支持 add、subtract、multiply、divide。")
    public Map<String, Object> calculate(@ToolParam(description = "左操作数") BigDecimal left,
                                         @ToolParam(description = "右操作数") BigDecimal right,
                                         @ToolParam(description = "操作符：add、subtract、multiply、divide") String operator) {
        BigDecimal result;
        if ("add".equals(operator)) {
            result = left.add(right);
        } else if ("subtract".equals(operator)) {
            result = left.subtract(right);
        } else if ("multiply".equals(operator)) {
            result = left.multiply(right);
        } else if ("divide".equals(operator)) {
            result = left.divide(right);
        } else {
            throw new IllegalArgumentException("不支持的操作符: " + operator);
        }

        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("left", left);
        map.put("right", right);
        map.put("operator", operator);
        map.put("result", result);
        return map;
    }
}
