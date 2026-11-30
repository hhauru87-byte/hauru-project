package com.lzh.models.system.pojo.entity;

import lombok.Data;

/** sys_config 表实体；沿用现有 id、k、v 三个字段，不扩展数据库结构。 */
@Data
public class SysConfigEntity {
    private Long id;
    private String configKey;
    private String configValue;
}
