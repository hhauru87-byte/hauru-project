package com.lzh.models.exam.pojo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 考试管理请求模型集合。
 *
 * <p>这些模型只描述接口输入；查询结果由 Mapper 组装成只读 Map，避免为每个列表投影
 * 再创建大量只有字段的 VO。</p>
 */
public final class ExamModels {

    private ExamModels() {
    }

    @Data
    public static class QuestionSaveReq {
        @NotBlank(message = "题型不能为空") private String questionType;
        @NotBlank(message = "题目内容不能为空") private String questionContent;
        @NotBlank(message = "正确答案不能为空") private String answerContent;
        private String analysisContent;
        @NotBlank(message = "难度不能为空") private String difficulty;
        @NotBlank(message = "状态不能为空") private String status;
        @Valid private List<QuestionOptionReq> options;
        @Valid private List<QuestionCourseReq> courseStages;
    }

    @Data
    public static class QuestionOptionReq {
        @NotBlank(message = "选项标识不能为空") private String optionKey;
        @NotBlank(message = "选项内容不能为空") private String optionContent;
        private Integer sortOrder;
    }

    @Data
    public static class QuestionCourseReq {
        @NotNull(message = "课程不能为空") @Positive private Long courseId;
        @NotBlank(message = "课程阶段不能为空") private String stageName;
    }

    @Data
    public static class StatusReq {
        @NotBlank(message = "状态不能为空") private String status;
    }

    @Data
    public static class PaperSaveReq {
        @NotBlank(message = "试卷名称不能为空") private String paperName;
        @NotNull(message = "课程不能为空") @Positive private Long courseId;
        private String stageName;
        @NotNull(message = "总分不能为空") @DecimalMin(value = "1.0", message = "总分必须至少为1")
        private BigDecimal totalScore;
        @NotEmpty(message = "试卷至少需要一道题") @Valid private List<PaperQuestionReq> questions;
    }

    @Data
    public static class PaperQuestionReq {
        @NotNull(message = "题目不能为空") @Positive private Long questionId;
        @NotNull(message = "题目分值不能为空") @DecimalMin(value = "1.0", message = "题目分值必须至少为1")
        private BigDecimal questionScore;
    }

    @Data
    public static class ExamSaveReq {
        @NotNull(message = "试卷不能为空") @Positive private Long paperId;
        @NotNull(message = "班级不能为空") @Positive private Long classId;
        @NotNull(message = "开考时间不能为空") private LocalDateTime startTime;
        @NotNull(message = "结束时间不能为空") private LocalDateTime endTime;
        @NotNull(message = "考试时长不能为空") @Positive private Integer durationMinutes;
        @NotNull(message = "监考人不能为空") @Positive private Long invigilatorUserId;
    }

    @Data
    public static class VisibilityReq {
        @NotNull(message = "答案可见状态不能为空") private Boolean answerVisible;
    }

    @Data
    public static class GradeReq {
        @NotEmpty(message = "批改结果不能为空") @Valid private List<GradeAnswerReq> answers;
    }

    @Data
    public static class GradeAnswerReq {
        @NotNull(message = "答题记录不能为空") @Positive private Long answerId;
        @NotNull(message = "得分不能为空") @DecimalMin(value = "0.0", message = "得分不能小于0")
        private BigDecimal score;
    }
}
