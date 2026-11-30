package com.lzh.models.system.mapper;

import com.lzh.models.system.pojo.entity.SysRoleEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysRoleQueryReq;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统角色 Mapper，对应 {@code mapper/system/SysRoleMapper.xml}。
 */
public interface SysRoleMapper {

    /** 统计符合条件的角色数量。 */
    long countByCondition(@Param("query") SysRoleQueryReq query);

    /** 分页查询符合条件的角色。 */
    List<SysRoleEntity> selectByCondition(@Param("query") SysRoleQueryReq query,
                                          @Param("offset") int offset,
                                          @Param("pageSize") int pageSize);

    /** 根据主键查询角色。 */
    SysRoleEntity selectById(@Param("id") Long id);

    /** 根据唯一角色编码查询角色。 */
    SysRoleEntity selectByCode(@Param("roleCode") String roleCode);

    /** 新增角色并回填数据库生成的主键。 */
    int insert(SysRoleEntity role);

    /** 根据 ID 动态更新非 null 字段。 */
    int updateById(SysRoleEntity role);

    /** 根据 ID 删除角色。 */
    int deleteById(@Param("id") Long id);

    /** 统计角色已经分配给多少个用户。 */
    long countUserRelations(@Param("roleId") Long roleId);

    /** 统计角色已经绑定多少个权限。 */
    long countPermissionRelations(@Param("roleId") Long roleId);

    /** 查询角色当前绑定的全部权限 ID。 */
    List<Long> selectPermissionIdsByRoleId(@Param("roleId") Long roleId);

    /** 统计给定权限 ID 中实际存在的数量，用于拒绝无效权限。 */
    long countPermissionsByIds(@Param("permissionIds") List<Long> permissionIds);

    /** 删除角色原有权限关系。 */
    int deleteRolePermissions(@Param("roleId") Long roleId);

    /** 批量写入角色权限关系。 */
    int insertRolePermissions(@Param("roleId") Long roleId,
                              @Param("permissionIds") List<Long> permissionIds);
}
