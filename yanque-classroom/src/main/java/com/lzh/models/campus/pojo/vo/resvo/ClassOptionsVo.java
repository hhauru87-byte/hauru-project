package com.lzh.models.campus.pojo.vo.resvo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** 班级新增、筛选、值班和讲师分配所需的全部关联选项。 */
@Data
@AllArgsConstructor
public class ClassOptionsVo {
    private List<ClassOptionItemVo> campuses;
    private List<ClassOptionItemVo> courses;
    private List<ClassOptionItemVo> headTeachers;
    private List<ClassOptionItemVo> teachers;
}
