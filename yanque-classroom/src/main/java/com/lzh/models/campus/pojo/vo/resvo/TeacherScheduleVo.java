package com.lzh.models.campus.pojo.vo.resvo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** 老师维度课表；前端据此绘制跨日期时间轴。 */
@Data
@AllArgsConstructor
public class TeacherScheduleVo {
    private Long teacherId;
    private String teacherName;
    private List<TeacherScheduleDetailVo> teacherDetailList;
}
