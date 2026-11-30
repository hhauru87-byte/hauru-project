-- Day05：考试管理动态目录与接口权限。
-- 可重复执行；超级管理员自动获得全部考试权限，普通角色在角色管理中按需分配。
START TRANSACTION;

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT 0, 'exam', '考试管理', 'MENU', NULL, 3000,
       '题库、试卷、考试安排与阅卷管理', 'ACTIVE', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code='exam');

SET @exam_root_id=(SELECT id FROM sys_permission WHERE permission_code='exam' LIMIT 1);

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @exam_root_id, 'exam:management', '考试工作台', 'MENU', NULL, 3010,
       '在一个工作台完成题库、组卷、排考和阅卷', 'ACTIVE', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code='exam:management');

SET @exam_menu_id=(SELECT id FROM sys_permission WHERE permission_code='exam:management' LIMIT 1);

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @exam_menu_id, seed.permission_code, seed.permission_name, 'API', seed.api_path,
       seed.sort_num, seed.description, 'ACTIVE', NOW(), NOW()
FROM (
    SELECT 'exam:management:read' permission_code, '查询考试关联选项' permission_name,
           'GET /yq-admin/api/exam-options' api_path, 3011 sort_num,
           '查询课程、阶段、班级和监考人员' description
    UNION ALL SELECT 'exam:question:read','查询考试题库','GET /yq-admin/api/examQuestions|GET /yq-admin/api/examQuestions/{id}',3012,'筛选题目并查看选项和课程阶段'
    UNION ALL SELECT 'exam:question:write','维护考试题目','POST /yq-admin/api/examQuestions|PUT /yq-admin/api/examQuestions/{id}|PUT /yq-admin/api/examQuestions/{id}/status',3013,'新增、修改及启停题目'
    UNION ALL SELECT 'exam:question:delete','删除考试题目','DELETE /yq-admin/api/examQuestions/{id}',3014,'删除未被试卷使用的题目'
    UNION ALL SELECT 'exam:paper:read','查询考试试卷','GET /yq-admin/api/examPapers|GET /yq-admin/api/examPapers/{id}',3015,'查询试卷及题目分值'
    UNION ALL SELECT 'exam:paper:write','维护考试试卷','POST /yq-admin/api/examPapers|PUT /yq-admin/api/examPapers/{id}',3016,'组卷并校验课程、阶段和总分'
    UNION ALL SELECT 'exam:paper:delete','删除考试试卷','DELETE /yq-admin/api/examPapers/{id}',3017,'删除未用于考试安排的试卷'
    UNION ALL SELECT 'exam:schedule:read','查询考试安排','GET /yq-admin/api/exams|GET /yq-admin/api/exams/{id}',3018,'查询班级考试场次'
    UNION ALL SELECT 'exam:schedule:write','维护考试安排','POST /yq-admin/api/exams|PUT /yq-admin/api/exams/{id}|PUT /yq-admin/api/exams/{id}/answer-visible',3019,'排考、编辑并发布答案成绩'
    UNION ALL SELECT 'exam:schedule:delete','删除考试安排','DELETE /yq-admin/api/exams/{id}',3020,'删除尚无学生考试记录的场次'
    UNION ALL SELECT 'exam:grade:write','考试阅卷','GET /yq-admin/api/exams/{id}/submissions|GET /yq-admin/api/exams/submissions/{recordId}|PUT /yq-admin/api/exams/submissions/{recordId}/grade',3021,'查看学生答卷并批改主观题'
) seed
WHERE NOT EXISTS (SELECT 1 FROM sys_permission p WHERE p.permission_code=seed.permission_code);

INSERT IGNORE INTO sys_role_permission(role_id,permission_id,created_at)
SELECT r.id,p.id,NOW() FROM sys_role r JOIN sys_permission p ON p.permission_code IN (
  'exam','exam:management','exam:management:read','exam:question:read','exam:question:write','exam:question:delete',
  'exam:paper:read','exam:paper:write','exam:paper:delete','exam:schedule:read','exam:schedule:write',
  'exam:schedule:delete','exam:grade:write'
) WHERE r.role_code='SUPER_ADMIN';

COMMIT;
