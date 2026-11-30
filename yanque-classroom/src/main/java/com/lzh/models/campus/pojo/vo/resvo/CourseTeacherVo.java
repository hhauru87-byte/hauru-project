package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

/** 从实际班级课表汇总出的课程关联讲师。 */
@Data
public class CourseTeacherVo {
    private Long id;
    private String teacherName;
    private String phone;
    private String classPeriods;
    private String stageNames;
    private Long lessonCount;
}
