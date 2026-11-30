package com.lzh.models.system.pojo.vo.reqvo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 修改动态配置请求；只更新实际传入的字段。 */
@Data
public class SysConfigUpdateReq {
    @Size(max = 100, message = "配置Key不能超过100个字符")
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9._-]*", message = "配置Key只能由字母、数字、点、横线和下划线组成，且必须以字母开头")
    private String configKey;

    @Size(max = 500, message = "配置值不能超过500个字符")
    private String configValue;

    public boolean hasAnyField() {
        return configKey != null || configValue != null;
    }
}
