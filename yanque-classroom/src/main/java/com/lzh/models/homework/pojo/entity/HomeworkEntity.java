package com.lzh.models.homework.pojo.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 管理端作业实体，对应 {@code homework} 表。 */
@Data
public class HomeworkEntity {
    private Long id;
    private String title;
    private String contentObjectKey;
    private String contentFileName;
    private String answerObjectKey;
    private String answerFileName;
    private Boolean answerStudentVisible;
    private Long classId;
    private LocalDate homeworkDate;
    private String classContent;
    private LocalDateTime startTime;
    private LocalDateTime deadline;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
