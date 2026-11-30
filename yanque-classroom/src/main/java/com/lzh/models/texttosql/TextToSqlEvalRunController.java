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

import java.util.List;
import java.util.Map;

/** Text-to-SQL 评测任务、结果和澄清管理接口。 */
@RestController
@RequestMapping("/api/textToSql/evalRuns")
public class TextToSqlEvalRunController {
    private final TextToSqlEvalRunService service;

    public TextToSqlEvalRunController(TextToSqlEvalRunService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(service.page(pageNum, pageSize, status));
    }

    @PostMapping
    public ApiResponse<Long> create(
            @Valid @RequestBody TextToSqlOperationsModels.EvalRunRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(service.detail(id));
    }

    @GetMapping("/{id}/results")
    public ApiResponse<List<Map<String, Object>>> results(@PathVariable Long id) {
        return ApiResponse.success(service.results(id));
    }

    @PostMapping("/results/{resultId}/clarify")
    public ApiResponse<Void> clarify(
            @PathVariable Long resultId,
            @Valid @RequestBody TextToSqlOperationsModels.EvalClarifyRequest request) {
        service.clarify(resultId, request);
        return ApiResponse.success();
    }
}
