package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.time.LocalDate;
import java.util.Date;

/** 值班列表与详情统一返回结构。 */
@Data
public class DutyRecordVo {
    private Long id;
    private Long classId;
    private String classPeriod;
    private Long campusId;
    private String campusLocation;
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
