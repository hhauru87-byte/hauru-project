package com.lzh.models.homework.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 发布作业请求；课程内容由后端从当天实际课表获取。 */
@Data
public class HomeworkCreateReq {
    @NotBlank(message = "作业标题不能为空") @Size(max = 100, message = "作业标题不能超过100个字符")
    private String title;
    @NotBlank(message = "作业文件对象Key不能为空") @Size(max = 500, message = "作业文件对象Key不能超过500个字符")
    private String contentObjectKey;
    @NotBlank(message = "作业文件名不能为空") @Size(max = 255, message = "作业文件名不能超过255个字符")
    private String contentFileName;
    @NotNull(message = "班级不能为空") @Positive(message = "班级ID不合法") private Long classId;
    @NotNull(message = "作业日期不能为空") private LocalDate homeworkDate;
    @NotNull(message = "开始时间不能为空") private LocalDateTime startTime;
    @NotNull(message = "截止时间不能为空") private LocalDateTime deadline;
    @Size(max = 500, message = "备注不能超过500个字符") private String remark;
}
