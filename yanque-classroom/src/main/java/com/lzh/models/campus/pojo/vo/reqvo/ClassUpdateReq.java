package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** 修改班级请求，只更新实际传入的字段。 */
@Data
public class ClassUpdateReq {
    @Size(max = 64, message = "班级期数不能超过64个字符")
    private String classPeriod;
    private Long headTeacherId;
    private Long campusId;
    private Long courseId;

    public boolean hasAnyField() {
        return classPeriod != null || headTeacherId != null || campusId != null || courseId != null;
    }
}
