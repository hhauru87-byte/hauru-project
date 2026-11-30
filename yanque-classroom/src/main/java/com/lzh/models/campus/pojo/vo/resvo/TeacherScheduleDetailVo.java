package com.lzh.models.campus.pojo.vo.resvo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;

/** 老师在某一天承担的一条班级课程。 */
@Data
@AllArgsConstructor
public class TeacherScheduleDetailVo {
    private Long classId;
    private String classPeriod;
    private LocalDate teachingDate;
    private String courseContent;
}
