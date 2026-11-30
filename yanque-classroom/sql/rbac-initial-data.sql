-- RBAC 初始角色和权限数据。
--
-- 该脚本由 Codex 生成但不会自动执行，请确认权限编码和 admin 用户后手动导入。
-- 脚本可以重复执行：唯一编码和联合唯一键会避免产生重复数据。

START TRANSACTION;

-- 1. 创建超级管理员角色。
INSERT INTO sys_role (role_code, role_name, description, status)
VALUES ('SUPER_ADMIN', '超级管理员', '拥有系统全部权限', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    role_name = VALUES(role_name),
    description = VALUES(description),
    status = VALUES(status);

SELECT id INTO @super_admin_role_id
FROM sys_role
WHERE role_code = 'SUPER_ADMIN';

-- 2. 创建系统管理根菜单。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(0, 'system', '系统管理', 'MENU', NULL, 10, '系统管理根菜单', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    status = VALUES(status);

SELECT id INTO @system_menu_id
FROM sys_permission
WHERE permission_code = 'system';

-- 3. 创建用户、角色、权限三个子菜单。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@system_menu_id, 'system:user', '用户管理', 'MENU', NULL, 1010, '系统用户管理菜单', 'ACTIVE'),
(@system_menu_id, 'system:role', '角色管理', 'MENU', NULL, 1020, '系统角色管理菜单', 'ACTIVE'),
(@system_menu_id, 'system:permission', '权限管理', 'MENU', NULL, 1030, '系统权限管理菜单', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    status = VALUES(status);

SELECT id INTO @user_menu_id FROM sys_permission WHERE permission_code = 'system:user';
SELECT id INTO @role_menu_id FROM sys_permission WHERE permission_code = 'system:role';
SELECT id INTO @permission_menu_id FROM sys_permission WHERE permission_code = 'system:permission';

-- 4. 用户管理权限编码，与 SysUserController 上的注解保持一致。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@user_menu_id, 'system:user:list', '查询用户列表', 'API', 'GET /yq-admin/api/sysUser', 1011, NULL, 'ACTIVE'),
(@user_menu_id, 'system:user:detail', '查询用户详情', 'API', 'GET /yq-admin/api/sysUser/{id}', 1012, NULL, 'ACTIVE'),
(@user_menu_id, 'system:user:create', '新增用户', 'BUTTON', NULL, 1013, NULL, 'ACTIVE'),
(@user_menu_id, 'system:user:update', '修改用户', 'BUTTON', NULL, 1014, NULL, 'ACTIVE'),
(@user_menu_id, 'system:user:delete', '删除用户', 'BUTTON', NULL, 1015, NULL, 'ACTIVE'),
(@user_menu_id, 'system:user:assign-role', '分配用户角色', 'API', 'PUT /yq-admin/api/sysUser/{id}/roles', 1016, '查询并保存用户角色关系', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    status = VALUES(status);

-- 5. 角色管理权限编码，与 SysRoleController 上的注解保持一致。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@role_menu_id, 'system:role:list', '查询角色列表', 'API', 'GET /yq-admin/api/roles', 1021, NULL, 'ACTIVE'),
(@role_menu_id, 'system:role:detail', '查询角色详情', 'API', 'GET /yq-admin/api/roles/{id}', 1022, NULL, 'ACTIVE'),
(@role_menu_id, 'system:role:create', '新增角色', 'BUTTON', NULL, 1023, NULL, 'ACTIVE'),
(@role_menu_id, 'system:role:update', '修改角色', 'BUTTON', NULL, 1024, NULL, 'ACTIVE'),
(@role_menu_id, 'system:role:delete', '删除角色', 'BUTTON', NULL, 1025, NULL, 'ACTIVE'),
(@role_menu_id, 'system:role:assign-permission', '分配角色权限', 'API', 'PUT /yq-admin/api/roles/{id}/permissions', 1026, '查询并保存角色权限关系', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    status = VALUES(status);

-- 6. 权限管理权限编码，与 SysPermissionController 上的注解保持一致。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@permission_menu_id, 'system:permission:list', '查询权限列表', 'API', 'GET /yq-admin/api/permissions', 1031, NULL, 'ACTIVE'),
(@permission_menu_id, 'system:permission:detail', '查询权限详情', 'API', 'GET /yq-admin/api/permissions/{id}', 1032, NULL, 'ACTIVE'),
(@permission_menu_id, 'system:permission:create', '新增权限', 'BUTTON', NULL, 1033, NULL, 'ACTIVE'),
(@permission_menu_id, 'system:permission:update', '修改权限', 'BUTTON', NULL, 1034, NULL, 'ACTIVE'),
(@permission_menu_id, 'system:permission:delete', '删除权限', 'BUTTON', NULL, 1035, NULL, 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    status = VALUES(status);

-- 7. 超级管理员绑定当前所有启用权限。
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT @super_admin_role_id, permission.id
FROM sys_permission permission
WHERE permission.status = 'ACTIVE'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 8. 如果系统存在 username=admin 的用户，则为其分配超级管理员角色。
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, @super_admin_role_id
FROM sys_user u
WHERE u.username = 'admin'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

COMMIT;
