package com.lzh.models.texttosql;

import com.lzh.comon.apires.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理端 Text-to-SQL 数据分析接口。 */
@RestController
@RequestMapping("/api/textToSql")
public class TextToSqlController {
    private final TextToSqlService textToSqlService;

    public TextToSqlController(TextToSqlService textToSqlService) {
        this.textToSqlService = textToSqlService;
    }

    /** 提交自然语言问题并返回SQL、查询结果和分析结论。 */
    @PostMapping("/route")
    public ApiResponse<TextToSqlModels.RouteResponse> route(
            @Valid @RequestBody TextToSqlModels.RouteRequest request) {
        return ApiResponse.success(textToSqlService.analyze(request));
    }

    /** 使用原会话ID合并用户补充信息并继续数据分析。 */
    @PostMapping("/continue")
    public ApiResponse<TextToSqlModels.RouteResponse> continueAnalysis(
            @Valid @RequestBody TextToSqlOperationsModels.ContinueRequest request) {
        return ApiResponse.success(textToSqlService.continueAnalysis(request));
    }
}
