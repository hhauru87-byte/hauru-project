package com.lzh.models.system.mapper;

import com.lzh.models.system.pojo.entity.SysPermissionEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysPermissionQueryReq;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统权限 Mapper，对应 {@code mapper/system/SysPermissionMapper.xml}。
 */
public interface SysPermissionMapper {

    /** 统计符合条件的权限数量。 */
    long countByCondition(@Param("query") SysPermissionQueryReq query);

    /** 分页查询符合条件的权限。 */
    List<SysPermissionEntity> selectByCondition(@Param("query") SysPermissionQueryReq query,
                                                @Param("offset") int offset,
                                                @Param("pageSize") int pageSize);

    /** 根据主键查询权限。 */
    SysPermissionEntity selectById(@Param("id") Long id);

    /** 根据唯一权限编码查询权限。 */
    SysPermissionEntity selectByCode(@Param("permissionCode") String permissionCode);

    /** 新增权限并回填主键。 */
    int insert(SysPermissionEntity permission);

    /** 根据 ID 动态更新非 null 字段。 */
    int updateById(SysPermissionEntity permission);

    /** 根据 ID 删除权限。 */
    int deleteById(@Param("id") Long id);

    /** 统计当前权限的直接子权限数量。 */
    long countChildren(@Param("parentId") Long parentId);

    /** 统计当前权限被多少个角色引用。 */
    long countRoleRelations(@Param("permissionId") Long permissionId);
}
