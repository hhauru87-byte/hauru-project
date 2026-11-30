package com.lzh.models.student;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 学生端接口请求模型；响应使用只读 Map 投影，字段直接与前端类型保持一致。 */
public final class StudentPortalModels {

    private StudentPortalModels() {
    }

    @Data
    public static class LoginReq {
        @NotBlank(message = "手机号不能为空") private String phone;
        private String password;
    }

    /** 学生登录后修改默认密码或个人密码。 */
    @Data
    public static class ChangePasswordReq {
        @NotBlank(message = "请输入原密码") private String oldPassword;
        @NotBlank(message = "请输入新密码") @Size(min = 6, max = 32, message = "新密码长度必须为6到32位") private String newPassword;
        @NotBlank(message = "请确认新密码") private String confirmPassword;
    }
    @Data
    public static class UploadReq {
        @NotBlank(message = "对象Key不能为空") private String objectKey;
        private String contentType;
    }

    @Data
    public static class HomeworkSubmitReq {
        @NotBlank(message = "提交文件对象Key不能为空") private String objectKey;
        @NotBlank(message = "提交文件名不能为空") private String fileName;
    }

    @Data
    public static class ExamSubmitReq {
        @NotEmpty(message = "答题内容不能为空") @Valid private List<ExamAnswerReq> answers;
    }

    @Data
    public static class ExamAnswerReq {
        @NotNull(message = "题目不能为空") @Positive private Long questionId;
        private String answerContent;
    }
}
