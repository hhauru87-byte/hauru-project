package com.lzh.models.homework.pojo.vo.reqvo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** 管理端作业分页查询参数。 */
@Data
public class HomeworkQueryReq {
    @Min(value = 1, message = "页码不能小于1") private Integer pageNum = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100") private Integer pageSize = 10;
    @Size(max = 100, message = "标题关键词不能超过100个字符") private String title;
    private Long classId;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate homeworkDate;

    public int getOffset() { return (pageNum - 1) * pageSize; }
}
