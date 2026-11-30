-- 班级管理需要的数据约束与 RESTful API 权限。
-- 脚本可重复执行：索引会先判断是否存在，权限编码和角色关系均去重。
START TRANSACTION;

-- 同一班级、同一日期、同一值班类型只能有一条记录。
-- MySQL 唯一索引允许多个 class_id=NULL，因此不会影响后续校区统一值班功能。
SET @class_duty_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_class_duty'
      AND index_name = 'uk_class_duty_date_type'
);
SET @class_duty_index_sql = IF(
    @class_duty_index_exists = 0,
    'ALTER TABLE sys_class_duty ADD UNIQUE KEY uk_class_duty_date_type (class_id, duty_date, duty_type)',
    'SELECT ''uk_class_duty_date_type already exists'''
);
PREPARE class_duty_index_stmt FROM @class_duty_index_sql;
EXECUTE class_duty_index_stmt;
DEALLOCATE PREPARE class_duty_index_stmt;

SET @class_menu_id = (
    SELECT id FROM sys_permission WHERE permission_code = 'campus:class' LIMIT 1
);

-- 使用一组内联权限定义集中初始化，避免重复 SQL 难以维护。
INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @class_menu_id, seed.permission_code, seed.permission_name, 'API', seed.api_path,
       seed.sort_num, seed.description, 'ACTIVE', NOW(), NOW()
FROM (
    SELECT 'campus:class:list' permission_code, '查询班级列表' permission_name,
           'GET /yq-admin/api/classes' api_path, 2101 sort_num,
           '分页查询班级、关联资料和业务统计' description
    UNION ALL SELECT 'campus:class:detail', '查询班级详情',
           'GET /yq-admin/api/classes/{id}', 2102, '查询单个班级完整资料'
    UNION ALL SELECT 'campus:class:create', '新增班级',
           'POST /yq-admin/api/classes', 2103, '创建班级并关联校区、课程和班主任'
    UNION ALL SELECT 'campus:class:update', '修改班级',
           'PUT /yq-admin/api/classes/{id}', 2104, '修改班级资料并保护已有课表和值班关系'
    UNION ALL SELECT 'campus:class:delete', '删除班级',
           'DELETE /yq-admin/api/classes/{id}', 2105, '删除未被课表和值班使用的班级'
    UNION ALL SELECT 'campus:class:options', '查询班级关联选项',
           'GET /yq-admin/api/classes/options', 2106, '查询校区、课程、班主任和讲师下拉项'
    UNION ALL SELECT 'campus:class:teachers', '查询班级讲师',
           'GET /yq-admin/api/classes/{id}/teachers', 2107, '从实际课表汇总班级授课讲师'
    UNION ALL SELECT 'campus:class-duty:list', '查询班级值班',
           'GET /yq-admin/api/classes/{id}/duties', 2111, '按日期范围查询班级值班'
    UNION ALL SELECT 'campus:class-duty:create', '新增班级值班',
           'POST /yq-admin/api/classes/{id}/duties', 2112, '创建班级晚自习或自习日值班'
    UNION ALL SELECT 'campus:class-duty:update', '修改班级值班',
           'PUT /yq-admin/api/classes/{id}/duties/{dutyId}', 2113, '修改班级值班并检查讲师时间冲突'
    UNION ALL SELECT 'campus:class-duty:delete', '删除班级值班',
           'DELETE /yq-admin/api/classes/{id}/duties/{dutyId}', 2114, '删除当前班级的一条值班记录'
    UNION ALL SELECT 'campus:class-schedule:list', '查询班级课表',
           'GET /yq-admin/api/classes/{id}/schedules', 2121, '查询用于课表管理的实际日程快照'
    UNION ALL SELECT 'campus:class-schedule:generate', '生成班级课表',
           'PUT /yq-admin/api/classes/{id}/schedules', 2122, '按课程详情和全局规则生成或覆盖课表'
    UNION ALL SELECT 'campus:class-schedule:delete', '清空班级课表',
           'DELETE /yq-admin/api/classes/{id}/schedules', 2123, '清空没有值班引用的班级课表'
    UNION ALL SELECT 'campus:class-stage:list', '查询课程阶段',
           'GET /yq-admin/api/classes/{id}/stages', 2131, '按阶段汇总课表日期、课时和讲师'
    UNION ALL SELECT 'campus:class-stage:assign-teacher', '分配阶段讲师',
           'PUT /yq-admin/api/classes/{id}/stages/{stageName}/teacher', 2132,
           '为班级课程阶段统一分配无日期冲突的讲师'
) seed
WHERE @class_menu_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM sys_permission p WHERE p.permission_code = seed.permission_code
  );

-- 超级管理员保留显式关系，角色管理页面可以完整回显所有班级权限。
INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT role.id, permission.id, NOW()
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'campus:class:list', 'campus:class:detail', 'campus:class:create',
    'campus:class:update', 'campus:class:delete', 'campus:class:options',
    'campus:class:teachers', 'campus:class-duty:list', 'campus:class-duty:create',
    'campus:class-duty:update', 'campus:class-duty:delete',
    'campus:class-schedule:list', 'campus:class-schedule:generate',
    'campus:class-schedule:delete', 'campus:class-stage:list',
    'campus:class-stage:assign-teacher'
)
WHERE role.role_code = 'SUPER_ADMIN';

COMMIT;
