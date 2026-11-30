package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

/** 从班级实际课表汇总出的讲师信息。 */
@Data
public class ClassLecturerVo {
    private Long id;
    private String teacherName;
    private String phone;
    private String stageNames;
    private Long lessonCount;
}
