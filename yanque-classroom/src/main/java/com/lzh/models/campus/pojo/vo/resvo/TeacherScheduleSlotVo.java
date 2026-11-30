package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 老师排课工作台中的单个课程槽位。
 *
 * <p>槽位来自班级已经生成的正常上课日程；teacherId 为空表示尚未分配讲师。</p>
 */
@Data
public class TeacherScheduleSlotVo {
    private Long classId;
    private String classPeriod;
    private String campusLocation;
    private LocalDate scheduleDate;
    private Long courseDetailId;
    private String stageName;
    private String courseContent;
    private Long teacherId;
    private String teacherName;
}
