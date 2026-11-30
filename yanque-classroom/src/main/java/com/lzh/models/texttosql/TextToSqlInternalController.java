package com.lzh.models.texttosql;

import com.lzh.comon.apires.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 只供 Python AI 服务调用的 Text-to-SQL 数据库执行接口。 */
@RestController
@RequestMapping("/internal/ai/text-to-sql")
public class TextToSqlInternalController {
    private final TextToSqlQueryService queryService;

    public TextToSqlInternalController(TextToSqlQueryService queryService) {
        this.queryService = queryService;
    }

    /** 校验内部令牌和 SQL 安全规则后执行订单域只读查询。 */
    @PostMapping("/execute")
    public ApiResponse<TextToSqlModels.ExecuteResponse> execute(
            @RequestHeader("X-Internal-Token") String internalToken,
            @Valid @RequestBody TextToSqlModels.ExecuteRequest request) {
        return ApiResponse.success(queryService.execute(internalToken, request));
    }
}
