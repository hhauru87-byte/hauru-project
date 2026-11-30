package com.lzh.models.users.mapper;

import com.lzh.models.users.pojo.entity.SysUserEntity;
import com.lzh.models.users.pojo.vo.reqvo.SysUserQueryReq;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统用户 MyBatis Mapper，对应 resources/mapper/user/SysUserMapper.xml。
 */
public interface SysUserMapper {

    /** 根据用户名查询用户，主要用于登录和用户名唯一性校验。 */
    SysUserEntity selectByUsername(@Param("username") String username);

    /** 根据用户 ID 查询用户。 */
    SysUserEntity selectByUserId(@Param("id") Long id);

    /** 统计符合查询条件的用户数量。 */
    long countSystemUsersByCondition(@Param("query") SysUserQueryReq query);

    /** 查询指定分页范围内的用户数据。 */
    List<SysUserEntity> selectSystemUsersByCondition(@Param("query") SysUserQueryReq query,
                                   @Param("offset") int offset,
                                   @Param("pageSize") int pageSize);

    /**
     * 插入用户。
     *
     * <p>XML 中启用了 useGeneratedKeys，成功后主键会回填到 user.id。
     */
    int insertSystemUser(SysUserEntity user);

    /** 根据 ID 动态更新非 null 字段。 */
    int updateSystemUserById(SysUserEntity user);

    /** 根据 ID 删除用户。 */
    int deleteSystemUserById(@Param("id") Long id);

    /** 查询用户当前拥有的全部角色 ID。 */
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    /** 统计给定角色 ID 中实际存在的数量，用于拒绝无效角色。 */
    long countRolesByIds(@Param("roleIds") List<Long> roleIds);

    /** 删除用户原有的角色关系，随后由业务层按完整集合重新写入。 */
    int deleteUserRoles(@Param("userId") Long userId);

    /** 批量写入用户角色关系。 */
    int insertUserRoles(@Param("userId") Long userId,
                        @Param("roleIds") List<Long> roleIds);
}
