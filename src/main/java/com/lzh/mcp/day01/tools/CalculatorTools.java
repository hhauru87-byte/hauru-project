package com.lzh.mcp.day01.tools;


import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class CalculatorTools {

    /**
     * 执行基础四则运算。
     *
     * @param left     左操作数
     * @param right    右操作数
     * @param operator 运算符，支持 add、subtract、multiply、divide
     * @return 包含原始参数和计算结果的结构化数据
     */
    @Tool(name = "calculate", description = "执行基础四则运算。operator 支持 add、subtract、multiply、divide。")
    public Map<String, Object> calculate(
            @ToolParam(description = "左操作数，例如 10") BigDecimal left,
            @ToolParam(description = "右操作数，例如 2") BigDecimal right,
            @ToolParam(description = "操作符：add、subtract、multiply、divide") String operator) {
        BigDecimal result;

        // 使用最直观的分支写法，分别处理四种运算。
        if ("add".equals(operator)) {
            result = left.add(right);
        } else if ("subtract".equals(operator)) {
            result = left.subtract(right);
        } else if ("multiply".equals(operator)) {
            result = left.multiply(right);
        } else if ("divide".equals(operator)) {
            if (BigDecimal.ZERO.compareTo(right) == 0) {
                throw new IllegalArgumentException("除数不能为 0");
            }
            result = left.divide(right, 8, RoundingMode.HALF_UP).stripTrailingZeros();
        } else {
            throw new IllegalArgumentException("不支持的 operator: " + operator);
        }

        // 把输入和结果一起返回，便于 Agent 核对本次运算。
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("left", left);
        response.put("right", right);
        response.put("operator", operator);
        response.put("result", result);
        return response;
    }

}
