package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增校区请求。
 */
@Data
public class CampusCreateReq {

    /** 校区详细地点。 */
    @NotBlank(message = "校区地点不能为空")
    @Size(max = 255, message = "校区地点不能超过255个字符")
    private String campusLocation;

    /** 校区负责人姓名。 */
    @NotBlank(message = "负责人不能为空")
    @Size(max = 64, message = "负责人不能超过64个字符")
    private String managerName;

    /**
     * 负责人电话。兼容手机号、座机、区号和国际号码中的常见字符。
     */
    @NotBlank(message = "负责人电话不能为空")
    @Size(max = 32, message = "负责人电话不能超过32个字符")
    @Pattern(regexp = "^[0-9+()\\-\\s]+$", message = "负责人电话格式不正确")
    private String managerPhone;
}
