package com.lzh.models.texttosql;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

/** 运行审计、人工反馈和评测管理接口使用的请求模型。 */
public final class TextToSqlOperationsModels {
    private TextToSqlOperationsModels() {
    }

    public record ContinueRequest(
            @NotBlank(message = "会话ID不能为空") String conversationId,
            @NotBlank(message = "补充信息不能为空") String userAnswer) {
    }

    public record FeedbackRequest(
            @NotBlank(message = "会话ID不能为空") String conversationId,
            @NotBlank(message = "反馈结果不能为空") String feedbackResult,
            String errorType,
            String comment) {
    }

    public record EvalAssertionRequest(
            @NotBlank(message = "实际字段不能为空") String actualKey,
            @NotBlank(message = "断言运算符不能为空") String operator,
            String expectedValue,
            Boolean required,
            BigDecimal weight,
            @NotBlank(message = "失败类型不能为空") String failureType,
            String referenceAnswer,
            String keyPoints,
            String forbiddenPoints,
            Integer minScore,
            Integer sortOrder,
            String remark) {
    }

    public record EvalQuestionRequest(
            @NotBlank(message = "评测问题不能为空") String question,
            @NotBlank(message = "业务标识不能为空") String businessId,
            @NotBlank(message = "业务名称不能为空") String businessName,
            @NotBlank(message = "评测目标不能为空") String evalTarget,
            @NotBlank(message = "样本分类不能为空") String sampleCategory,
            String judgeNote,
            String remark,
            @NotBlank(message = "状态不能为空") String status,
            @NotEmpty(message = "至少需要一条评测断言") List<@Valid EvalAssertionRequest> assertions) {
    }

    public record EvalRunRequest(
            @NotBlank(message = "任务名称不能为空") String name,
            @NotEmpty(message = "至少选择一个评测样本") List<Long> evalQuestionIds) {
    }

    public record EvalClarifyRequest(
            @NotBlank(message = "补充信息不能为空") String userAnswer) {
    }

    public record PageQuery(
            @Min(value = 1, message = "页码必须大于0") int pageNum,
            @Min(value = 1, message = "每页数量必须大于0")
            @Max(value = 100, message = "每页最多100条") int pageSize) {
    }
}
