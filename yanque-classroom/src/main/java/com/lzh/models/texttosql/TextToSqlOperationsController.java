package com.lzh.models.texttosql;

import com.lzh.comon.apires.ApiResponse;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 运行记录、节点轨迹和人工反馈管理接口。 */
@RestController
@RequestMapping("/api/textToSql")
public class TextToSqlOperationsController {
    private final TextToSqlRunService runService;

    public TextToSqlOperationsController(TextToSqlRunService runService) {
        this.runService = runService;
    }

    @GetMapping("/runs")
    public ApiResponse<PageResult<Map<String, Object>>> runs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String conversationId,
            @RequestParam(required = false) String businessId,
            @RequestParam(required = false) String questionType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sqlAction,
            @RequestParam(required = false) Boolean clarified,
            @RequestParam(required = false) String feedbackResult,
            @RequestParam(required = false) String sourceType) {
        return ApiResponse.success(runService.page(pageNum, pageSize, keyword, conversationId,
                businessId, questionType, status, sqlAction, clarified, feedbackResult, sourceType));
    }

    @GetMapping("/runs/{id}")
    public ApiResponse<Map<String, Object>> runDetail(@PathVariable Long id) {
        return ApiResponse.success(runService.detail(id));
    }

    @PostMapping("/feedback")
    public ApiResponse<Long> feedback(
            @Valid @RequestBody TextToSqlOperationsModels.FeedbackRequest request) {
        return ApiResponse.success(runService.feedback(request));
    }
}

