package com.lzh.models.student.admin;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 学生管理写操作请求。 */
public final class StudentAdminModels {
    private StudentAdminModels() { }

    @Data
    public static class AssignClassReq {
        /** 传 null 表示解除分班。 */
        private Long classId;
    }

    @Data
    public static class StatusReq {
        @NotBlank(message = "学生状态不能为空")
        private String status;
    }
}
