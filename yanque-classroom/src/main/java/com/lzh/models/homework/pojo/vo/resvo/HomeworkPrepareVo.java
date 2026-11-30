package com.lzh.models.homework.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 选择班级和上课日后返回的作业发布预填信息。 */
@Data
public class HomeworkPrepareVo {
    private Long classId;
    private String classPeriod;
    private Long courseId;
    private String courseName;
    private String teachingMode;
    private LocalDate homeworkDate;
    private String stageName;
    private String classContent;
    private String teacherName;
    private String defaultTitle;
    private LocalDateTime startTime;
    private LocalDateTime deadline;
}
