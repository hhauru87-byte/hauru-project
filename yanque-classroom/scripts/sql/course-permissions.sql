-- 课程详情的同一课程、同一天只能有一条记录；ONLINE 的 day_number 为 NULL，可保存多条。
SET @course_day_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_course_detail'
      AND index_name = 'uk_course_detail_day'
);
SET @course_day_index_sql = IF(
    @course_day_index_exists = 0,
    'ALTER TABLE sys_course_detail ADD UNIQUE KEY uk_course_detail_day (course_id, day_number)',
    'SELECT ''uk_course_detail_day already exists'''
);
PREPARE course_day_index_stmt FROM @course_day_index_sql;
EXECUTE course_day_index_stmt;
DEALLOCATE PREPARE course_day_index_stmt;

-- 课程主表接口权限。
INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:list', '查询课程列表', 'API', 'GET /yq-admin/api/courses', 2011,
       '分页查询课程及详情、班级、讲师统计', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:list');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:detail', '查询课程详情', 'API', 'GET /yq-admin/api/courses/{id}', 2012,
       '查询单个课程资料及关联统计', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:detail');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:create', '新增课程', 'API', 'POST /yq-admin/api/courses', 2013,
       '创建课程主表资料', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:create');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:update', '修改课程', 'API', 'PUT /yq-admin/api/courses/{id}', 2014,
       '修改课程主表资料', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:update');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:delete', '删除课程', 'API', 'DELETE /yq-admin/api/courses/{id}', 2015,
       '删除未被班级和课表使用的课程', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:delete');

-- 课程详情子资源接口权限。
INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course-detail:list', '查询课程大纲', 'API', 'GET /yq-admin/api/courses/{courseId}/details', 2021,
       '查询动态排序后的全部课程详情', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course-detail:list');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course-detail:detail', '查询大纲详情', 'API', 'GET /yq-admin/api/courses/{courseId}/details/{detailId}', 2022,
       '查询单条课程详情', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course-detail:detail');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course-detail:create', '新增课程大纲', 'API', 'POST /yq-admin/api/courses/{courseId}/details', 2023,
       '在指定天数插入课程详情并动态后移后续内容', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course-detail:create');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course-detail:update', '修改课程大纲', 'API', 'PUT /yq-admin/api/courses/{courseId}/details/{detailId}', 2024,
       '修改课程阶段、内容或位置', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course-detail:update');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course-detail:delete', '删除课程大纲', 'API', 'DELETE /yq-admin/api/courses/{courseId}/details/{detailId}', 2025,
       '删除未被课表使用的详情并补齐后续天数', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course-detail:delete');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course-detail:reorder', '调整课程顺序', 'API', 'PUT /yq-admin/api/courses/{courseId}/details/{detailId}/position', 2026,
       '动态前移或后移课程详情', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course-detail:reorder');

-- 关联班级、实际讲师与 Excel 导出权限。
INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:relations', '查询课程关联资源', 'API', 'GET /yq-admin/api/courses/{id}/classes|teachers', 2031,
       '查看使用课程的班级及实际授课讲师', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:relations');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
SELECT id, 'campus:course:export', '导出课程课表', 'API', 'GET /yq-admin/api/courses/{id}/schedule.xlsx', 2032,
       '导出课程大纲、关联班级及实际课表 Excel', 'ACTIVE'
FROM sys_permission p
WHERE p.permission_code = 'campus:course'
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:course:export');

-- 超级管理员显式关联全部课程接口权限，方便权限管理页面完整展示授权关系。
INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT r.id, p.id, NOW()
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
    'campus:course:list', 'campus:course:detail', 'campus:course:create',
    'campus:course:update', 'campus:course:delete', 'campus:course-detail:list',
    'campus:course-detail:detail', 'campus:course-detail:create',
    'campus:course-detail:update', 'campus:course-detail:delete',
    'campus:course-detail:reorder', 'campus:course:relations', 'campus:course:export'
)
WHERE r.role_code = 'SUPER_ADMIN';
