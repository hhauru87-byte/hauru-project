package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;

/** Excel 班级课表工作表使用的扁平行数据。 */
@Data
public class CourseScheduleExportRow {
    private Long classId;
    private String classPeriod;
    private String campusLocation;
    private LocalDate scheduleDate;
    private Integer dayNumber;
    private String stageName;
    private String courseContent;
    private String classType;
    private String teacherName;
}
