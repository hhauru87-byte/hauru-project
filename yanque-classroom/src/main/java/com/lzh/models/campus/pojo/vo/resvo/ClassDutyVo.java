package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;
import java.util.Date;

/** 班级值班响应，包含自动时间和讲师名称。 */
@Data
public class ClassDutyVo {
    private Long id;
    private Long classId;
    private Long campusId;
    private Long teacherId;
    private String teacherName;
    private LocalDate dutyDate;
    private String dutyType;
    private String startTime;
    private String endTime;
    private String remark;
    private Date createdAt;
    private Date updatedAt;
}
