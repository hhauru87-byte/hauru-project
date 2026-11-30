package com.lzh.models.texttosql;

import com.lzh.comon.apires.ApiResponse;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Text-to-SQL 评测样本与断言管理接口。 */
@RestController
@RequestMapping("/api/textToSql/evalQuestions")
public class TextToSqlEvalQuestionController {
    private final TextToSqlEvalQuestionService service;

    public TextToSqlEvalQuestionController(TextToSqlEvalQuestionService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String businessId,
            @RequestParam(required = false) String evalTarget,
            @RequestParam(required = false) String sampleCategory,
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(service.page(pageNum, pageSize, keyword, businessId,
                evalTarget, sampleCategory, sourceType, status));
    }

    @GetMapping("/metadata")
    public ApiResponse<Map<String, Object>> metadata() {
        return ApiResponse.success(service.metadata());
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(service.detail(id));
    }

    @PostMapping
    public ApiResponse<Long> create(
            @Valid @RequestBody TextToSqlOperationsModels.EvalQuestionRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(
            @PathVariable Long id,
            @Valid @RequestBody TextToSqlOperationsModels.EvalQuestionRequest request) {
        service.update(id, request);
        return ApiResponse.success();
    }

    @PostMapping("/fromRun/{runId}")
    public ApiResponse<Long> createFromRun(@PathVariable Long runId) {
        return ApiResponse.success(service.createFromRun(runId));
    }
}
