package com.lzh.models.system.mapper;

import com.lzh.models.system.pojo.entity.SysConfigEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** sys_config 管理 Mapper；字段别名隔离数据库缩写 k、v。 */
public interface SysConfigMapper {

    @Select("""
            <script>
            select count(*) from sys_config
            <where>
              <if test='keyword != null and keyword != ""'>
                (k like concat('%',#{keyword},'%') or v like concat('%',#{keyword},'%'))
              </if>
            </where>
            </script>
            """)
    long count(@Param("keyword") String keyword);

    @Select("""
            <script>
            select id,k config_key,v config_value from sys_config
            <where>
              <if test='keyword != null and keyword != ""'>
                (k like concat('%',#{keyword},'%') or v like concat('%',#{keyword},'%'))
              </if>
            </where>
            order by k asc,id asc limit #{pageSize} offset #{offset}
            </script>
            """)
    List<SysConfigEntity> selectPage(@Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    @Select("select id,k config_key,v config_value from sys_config where id=#{id}")
    SysConfigEntity selectById(@Param("id") Long id);

    @Select("select id,k config_key,v config_value from sys_config where k=#{configKey}")
    SysConfigEntity selectByKey(@Param("configKey") String configKey);

    @Insert("insert into sys_config(k,v) values(#{configKey},#{configValue})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysConfigEntity entity);

    @Update("""
            <script>
            update sys_config
            <set>
              <if test='configKey != null'>k=#{configKey},</if>
              <if test='configValue != null'>v=#{configValue},</if>
            </set>
            where id=#{id}
            </script>
            """)
    int updateById(SysConfigEntity entity);

    @Delete("delete from sys_config where id=#{id}")
    int deleteById(@Param("id") Long id);
}
