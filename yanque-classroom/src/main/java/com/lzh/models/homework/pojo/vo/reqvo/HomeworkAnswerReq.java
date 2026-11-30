package com.lzh.models.homework.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 发布或替换作业答案请求。 */
@Data
public class HomeworkAnswerReq {
    @NotBlank(message = "答案文件对象Key不能为空") @Size(max = 500, message = "答案对象Key不能超过500个字符")
    private String answerObjectKey;
    @NotBlank(message = "答案文件名不能为空") @Size(max = 255, message = "答案文件名不能超过255个字符")
    private String answerFileName;
    @NotNull(message = "答案可见状态不能为空") private Boolean answerStudentVisible;
}
