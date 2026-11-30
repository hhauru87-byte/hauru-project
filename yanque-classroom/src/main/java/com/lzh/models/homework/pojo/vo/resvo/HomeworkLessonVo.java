package com.lzh.models.homework.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/** 班级可发布作业的正常上课日；自习、休息和节假日不会进入列表。 */
@Data
public class HomeworkLessonVo {
    private Long scheduleId;
    private Long classId;
    private LocalDate scheduleDate;
    private Long courseDetailId;
    private String stageName;
    private String courseContent;
    private Long teacherId;
    private String teacherName;
    private Long homeworkId;
    private Boolean alreadyPublished;
}
