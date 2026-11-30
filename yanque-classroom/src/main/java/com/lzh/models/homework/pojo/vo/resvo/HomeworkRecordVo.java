package com.lzh.models.homework.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 作业列表与详情响应，包含班级、课程、文件和提交统计。 */
@Data
public class HomeworkRecordVo {
    private Long id;
    private String title;
    private String contentObjectKey;
    private String contentFileName;
    private String answerObjectKey;
    private String answerFileName;
    private Boolean answerStudentVisible;
    private Long classId;
    private String classPeriod;
    private Long courseId;
    private String courseName;
    private String campusLocation;
    private LocalDate homeworkDate;
    private String classContent;
    private LocalDateTime startTime;
    private LocalDateTime deadline;
    private String remark;
    private Long submissionCount;
    private Long gradedCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
