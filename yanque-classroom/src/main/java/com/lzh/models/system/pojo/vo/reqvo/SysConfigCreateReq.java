package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新增动态配置请求。 */
@Data
public class SysConfigCreateReq {
    @NotBlank(message = "配置Key不能为空")
    @Size(max = 100, message = "配置Key不能超过100个字符")
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9._-]*", message = "配置Key只能由字母、数字、点、横线和下划线组成，且必须以字母开头")
    private String configKey;

    @NotBlank(message = "配置值不能为空")
    @Size(max = 500, message = "配置值不能超过500个字符")
    private String configValue;
}
