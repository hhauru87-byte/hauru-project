-- 用户角色、角色权限分配功能的增量权限数据。
--
-- 现有数据库执行本脚本即可；脚本可重复执行，不会产生重复权限或关系。

START TRANSACTION;

SELECT id INTO @user_menu_id FROM sys_permission WHERE permission_code = 'system:user';
SELECT id INTO @role_menu_id FROM sys_permission WHERE permission_code = 'system:role';

-- 用户管理新增“分配角色”接口权限。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@user_menu_id, 'system:user:assign-role', '分配用户角色', 'API',
 'PUT /yq-admin/api/sysUser/{id}/roles', 1016, '查询并保存用户角色关系', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    status = VALUES(status);

-- 角色管理新增“分配权限”接口权限。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@role_menu_id, 'system:role:assign-permission', '分配角色权限', 'API',
 'PUT /yq-admin/api/roles/{id}/permissions', 1026, '查询并保存角色权限关系', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    status = VALUES(status);

-- 超级管理员角色同步绑定新增权限，保证角色资料和实际放行规则一致。
SELECT id INTO @super_admin_role_id FROM sys_role WHERE role_code = 'SUPER_ADMIN';
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT @super_admin_role_id, permission.id
FROM sys_permission permission
WHERE permission.permission_code IN (
    'system:user:assign-role',
    'system:role:assign-permission'
)
  AND @super_admin_role_id IS NOT NULL
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

COMMIT;
