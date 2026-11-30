-- Day04：课程作业标准、TOS 预签名权限及动态过期时间。
-- 可重复执行，不会覆盖管理员已经调整过的动态配置值。
START TRANSACTION;

INSERT INTO sys_config (k, v)
SELECT 'tos.upload.expire.seconds', '600'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE k = 'tos.upload.expire.seconds');

INSERT INTO sys_config (k, v)
SELECT 'tos.preview.expire.seconds', '300'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE k = 'tos.preview.expire.seconds');

SET @homework_menu_id = (
    SELECT id FROM sys_permission WHERE permission_code = 'campus:homework' LIMIT 1
);

UPDATE sys_permission
SET permission_name = '作业管理',
    description = '按课程教学日或阶段维护Markdown作业标准并直传TOS',
    status = 'ACTIVE', updated_at = NOW()
WHERE id = @homework_menu_id;

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT seed.parent_id, seed.permission_code, seed.permission_name, 'API', seed.api_path,
       seed.sort_num, seed.description, 'ACTIVE', NOW(), NOW()
FROM (
    SELECT @homework_menu_id parent_id, 'campus:homework-template:list' permission_code,
           '查询课程作业标准' permission_name,
           'GET /yq-admin/api/courses/{courseId}/homework-templates|GET /yq-admin/api/upload/presign-download' api_path,
           2061 sort_num, '查询课程作业标准并生成文件预览地址' description
    UNION ALL SELECT @homework_menu_id, 'campus:homework-template:detail',
           '查询作业标准详情',
           'GET /yq-admin/api/courses/{courseId}/homework-templates/{templateId}',
           2062, '查询单条课程作业标准'
    UNION ALL SELECT @homework_menu_id, 'campus:homework-template:write',
           '维护课程作业标准',
           'POST|PUT /yq-admin/api/courses/{courseId}/homework-templates|POST /yq-admin/api/upload/presign-upload',
           2063, '申请TOS上传预签名并新增、替换、启停课程作业标准'
    UNION ALL SELECT @homework_menu_id, 'campus:homework-template:delete',
           '删除课程作业标准',
           'DELETE /yq-admin/api/courses/{courseId}/homework-templates/{templateId}',
           2064, '删除课程作业标准数据库关联'
) seed
WHERE seed.parent_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM sys_permission permission
      WHERE permission.permission_code = seed.permission_code
  );

-- 超级管理员显式拥有新接口权限，普通角色仍由角色管理页面按需分配。
INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT role.id, permission.id, NOW()
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'campus:homework-template:list', 'campus:homework-template:detail',
    'campus:homework-template:write', 'campus:homework-template:delete'
)
WHERE role.role_code = 'SUPER_ADMIN';

COMMIT;
