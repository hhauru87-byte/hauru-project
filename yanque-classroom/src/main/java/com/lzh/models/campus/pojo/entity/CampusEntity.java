package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.util.Date;

/**
 * 校区实体，对应数据库表 {@code sys_campus}。
 */
@Data
public class CampusEntity {

    /** 校区主键 ID。 */
    private Long id;

    /** 线下校区的详细地点。 */
    private String campusLocation;

    /** 校区负责人姓名。 */
    private String managerName;

    /** 校区负责人联系电话。 */
    private String managerPhone;

    /** 创建时间。 */
    private Date createdAt;

    /** 最后更新时间。 */
    private Date updatedAt;
}
