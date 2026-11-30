package com.lzh.models.interview;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 模拟面试学生接口与 Python 接口共用的数据模型。 */
public final class MockInterviewModels {
    private MockInterviewModels() {
    }

    @Data
    public static class SaveResumeReq {
        @NotBlank(message = "简历对象Key不能为空") private String objectKey;
        @NotBlank(message = "简历文件名不能为空") private String fileName;
        @NotNull @Positive private Long fileSize;
    }

    @Data
    public static class AnswerReq {
        @NotBlank(message = "回答请求标识不能为空")
        @Size(max = 64, message = "回答请求标识不能超过64个字符")
        private String requestId;
        @NotBlank(message = "请输入本轮回答")
        @Size(max = 10000, message = "单次回答不能超过10000个字符")
        private String content;
    }

    @Data
    public static class VoiceAnswerReq {
        @NotBlank(message = "回答请求标识不能为空") @Size(max = 64) private String requestId;
        @NotBlank(message = "录音对象Key不能为空") private String objectKey;
        @NotBlank(message = "录音文件名不能为空") private String fileName;
        @NotNull @Positive private Long fileSize;
    }

    /** 请求把当前面试问题合成为语音。 */
    @Data
    public static class TtsReq {
        @NotBlank(message = "朗读文本不能为空")
        @Size(max = 2000, message = "单次朗读不能超过2000个字符")
        private String text;
    }

    /** 学生把录音直传 TOS 后提交的复盘档案信息。 */
    @Data
    public static class CreateRecordingReviewReq {
        @NotBlank(message = "录音对象Key不能为空") private String objectKey;
        @NotBlank(message = "录音文件名不能为空") private String fileName;
        @NotNull @Positive private Long fileSize;
        @Size(max = 1000, message = "复盘备注不能超过1000个字符") private String remark;
    }

    @Data
    public static class ProfileRequest {
        private String resumeText;
    }

    @Data
    public static class NextQuestionRequest {
        private Map<String, Object> profile;
        private List<Map<String, Object>> history;
        private List<Map<String, Object>> candidates;
    }

    @Data
    public static class ReviewRequest {
        private String resumeText;
        private List<Map<String, Object>> messages;
    }

    @Data
    public static class DialoguePolishRequest {
        private List<Map<String, Object>> utterances;
    }
}
