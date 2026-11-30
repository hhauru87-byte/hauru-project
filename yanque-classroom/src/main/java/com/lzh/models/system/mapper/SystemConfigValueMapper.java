package com.lzh.models.system.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** sys_config 的轻量只读 Mapper，供预签名等高频业务配置读取。 */
public interface SystemConfigValueMapper {

    /** 按唯一配置 Key 查询字符串值。 */
    @Select("select v from sys_config where k = #{key} limit 1")
    String selectValue(@Param("key") String key);
}
