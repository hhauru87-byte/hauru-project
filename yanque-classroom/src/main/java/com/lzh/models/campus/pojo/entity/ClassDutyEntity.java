package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.time.LocalDate;
import java.util.Date;

/** 班级值班实体，对应 class_id 不为空的 {@code sys_class_duty}。 */
@Data
public class ClassDutyEntity {
    private Long id;
    private Long classId;
    private Long campusId;
    private Long teacherId;
    private LocalDate dutyDate;
    private String dutyType;
    private String startTime;
    private String endTime;
    private String remark;
    private String teacherName;
    private Date createdAt;
    private Date updatedAt;
}
