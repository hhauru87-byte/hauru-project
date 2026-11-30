package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改校区请求；只更新实际传入的字段。
 */
@Data
public class CampusUpdateReq {

    @Size(max = 255, message = "校区地点不能超过255个字符")
    private String campusLocation;

    @Size(max = 64, message = "负责人不能超过64个字符")
    private String managerName;

    @Size(max = 32, message = "负责人电话不能超过32个字符")
    @Pattern(regexp = "^[0-9+()\\-\\s]+$", message = "负责人电话格式不正确")
    private String managerPhone;

    /** 判断请求中是否至少包含一个可更新字段。 */
    public boolean hasAnyField() {
        return campusLocation != null || managerName != null || managerPhone != null;
    }
}
