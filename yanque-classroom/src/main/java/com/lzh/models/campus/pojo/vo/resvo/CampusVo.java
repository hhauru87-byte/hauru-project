package com.lzh.models.campus.pojo.vo.resvo;

import lombok.Data;

import java.util.Date;

/**
 * 返回给前端的校区资料。
 */
@Data
public class CampusVo {

    private Long id;
    private String campusLocation;
    private String managerName;
    private String managerPhone;
    private Date createdAt;
    private Date updatedAt;
}
