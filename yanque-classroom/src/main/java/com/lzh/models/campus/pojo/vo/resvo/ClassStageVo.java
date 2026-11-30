package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/** 班级课表按课程阶段汇总的讲师分配信息。 */
@Data
public class ClassStageVo {
    private String stageName;
    private LocalDate firstScheduleDate;
    private LocalDate lastScheduleDate;
    private Long lessonCount;
    private Long teacherId;
    private String teacherName;
    /** true 表示该阶段存在未分配或多讲师混用，需要重新统一分配。 */
    private Boolean mixedAssignment;
}
