package com.lzh.models.campus.pojo.vo.resvo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 班级表单下拉项，extra 用于展示手机号、授课方式等辅助信息。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClassOptionItemVo {
    private Long id;
    private String name;
    private String extra;
}
