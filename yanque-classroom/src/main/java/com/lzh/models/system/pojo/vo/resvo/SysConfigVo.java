package com.lzh.models.system.pojo.vo.resvo;

import lombok.Data;

/** 动态配置响应；valueType 由当前值推断，仅用于前端选择合适编辑器。 */
@Data
public class SysConfigVo {
    private Long id;
    private String configKey;
    private String configValue;
    private String valueType;
    private boolean builtIn;
}
