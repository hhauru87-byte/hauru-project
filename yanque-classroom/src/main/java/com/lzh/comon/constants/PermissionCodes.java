package com.lzh.comon.constants;

/**
 * 当前系统 Controller 使用的权限编码。
 *
 * <p>注解参数必须是编译期常量，因此集中定义在这里，避免各 Controller
 * 手写字符串产生拼写不一致。</p>
 */
public final class PermissionCodes {

    public static final String USER_LIST = "system:user:list";
    public static final String USER_DETAIL = "system:user:detail";
    public static final String USER_CREATE = "system:user:create";
    public static final String USER_UPDATE = "system:user:update";
    public static final String USER_DELETE = "system:user:delete";
    public static final String USER_ASSIGN_ROLE = "system:user:assign-role";

    public static final String ROLE_LIST = "system:role:list";
    public static final String ROLE_DETAIL = "system:role:detail";
    public static final String ROLE_CREATE = "system:role:create";
    public static final String ROLE_UPDATE = "system:role:update";
    public static final String ROLE_DELETE = "system:role:delete";
    public static final String ROLE_ASSIGN_PERMISSION = "system:role:assign-permission";

    public static final String PERMISSION_LIST = "system:permission:list";
    public static final String PERMISSION_DETAIL = "system:permission:detail";
    public static final String PERMISSION_CREATE = "system:permission:create";
    public static final String PERMISSION_UPDATE = "system:permission:update";
    public static final String PERMISSION_DELETE = "system:permission:delete";

    /** 动态配置 RESTful CRUD 权限。 */
    public static final String CONFIG_LIST = "system:config:list";
    public static final String CONFIG_DETAIL = "system:config:detail";
    public static final String CONFIG_CREATE = "system:config:create";
    public static final String CONFIG_UPDATE = "system:config:update";
    public static final String CONFIG_DELETE = "system:config:delete";

    /** 提示词模板、历史版本和发布回滚权限。 */
    public static final String PROMPT_READ = "knowledge:prompt:read";
    public static final String PROMPT_WRITE = "knowledge:prompt:write";
    public static final String PROMPT_DELETE = "knowledge:prompt:delete";
    public static final String PROMPT_PUBLISH = "knowledge:prompt:publish";

    /** 校区管理接口权限，与 CampusController 的 RESTful 方法一一对应。 */
    public static final String CAMPUS_LIST = "campus:campus:list";
    public static final String CAMPUS_DETAIL = "campus:campus:detail";
    public static final String CAMPUS_CREATE = "campus:campus:create";
    public static final String CAMPUS_UPDATE = "campus:campus:update";
    public static final String CAMPUS_DELETE = "campus:campus:delete";

    /** 课程主表、课程大纲、关联资源和 Excel 导出的接口权限。 */
    public static final String COURSE_LIST = "campus:course:list";
    public static final String COURSE_DETAIL = "campus:course:detail";
    public static final String COURSE_CREATE = "campus:course:create";
    public static final String COURSE_UPDATE = "campus:course:update";
    public static final String COURSE_DELETE = "campus:course:delete";
    public static final String COURSE_DETAIL_LIST = "campus:course-detail:list";
    public static final String COURSE_DETAIL_ITEM = "campus:course-detail:detail";
    public static final String COURSE_DETAIL_CREATE = "campus:course-detail:create";
    public static final String COURSE_DETAIL_UPDATE = "campus:course-detail:update";
    public static final String COURSE_DETAIL_DELETE = "campus:course-detail:delete";
    public static final String COURSE_DETAIL_REORDER = "campus:course-detail:reorder";
    public static final String COURSE_RELATION_LIST = "campus:course:relations";
    public static final String COURSE_EXPORT = "campus:course:export";
    /** 班级主资料、班级值班、课表生成和阶段讲师分配权限。 */
    public static final String CLASS_LIST = "campus:class:list";
    public static final String CLASS_DETAIL = "campus:class:detail";
    public static final String CLASS_CREATE = "campus:class:create";
    public static final String CLASS_UPDATE = "campus:class:update";
    public static final String CLASS_DELETE = "campus:class:delete";
    public static final String CLASS_OPTIONS = "campus:class:options";
    public static final String CLASS_TEACHERS = "campus:class:teachers";
    public static final String CLASS_DUTY_LIST = "campus:class-duty:list";
    public static final String CLASS_DUTY_CREATE = "campus:class-duty:create";
    public static final String CLASS_DUTY_UPDATE = "campus:class-duty:update";
    public static final String CLASS_DUTY_DELETE = "campus:class-duty:delete";
    public static final String CLASS_SCHEDULE_LIST = "campus:class-schedule:list";
    public static final String CLASS_SCHEDULE_GENERATE = "campus:class-schedule:generate";
    public static final String CLASS_SCHEDULE_DELETE = "campus:class-schedule:delete";
    public static final String CLASS_SCHEDULE_ADJUST = "campus:class-schedule:adjust";
    public static final String CLASS_STAGE_LIST = "campus:class-stage:list";
    public static final String CLASS_STAGE_ASSIGN_TEACHER = "campus:class-stage:assign-teacher";
    /** 独立课表页和老师课表页使用的接口权限。 */
    public static final String CLASS_SCHEDULE_DETAIL = "campus:schedule:detail";
    public static final String CLASS_SCHEDULE_TEMPORARY = "campus:schedule:temporary";
    public static final String TEACHER_SCHEDULE_LIST = "campus:teacher-schedule:list";
    public static final String TEACHER_SCHEDULE_ASSIGN = "campus:teacher-schedule:assign";
    /** 全局值班 CRUD 与日期排班面板权限。 */
    public static final String DUTY_LIST = "campus:duty:list";
    public static final String DUTY_DETAIL = "campus:duty:detail";
    public static final String DUTY_CREATE = "campus:duty:create";
    public static final String DUTY_UPDATE = "campus:duty:update";
    public static final String DUTY_DELETE = "campus:duty:delete";
    public static final String DUTY_DAILY = "campus:duty:daily";
    public static final String DUTY_DAILY_SAVE = "campus:duty:daily-save";

    /** 课程作业标准页面、文件预签名和 CRUD 权限。 */
    public static final String HOMEWORK_TEMPLATE_LIST = "campus:homework-template:list";
    public static final String HOMEWORK_TEMPLATE_DETAIL = "campus:homework-template:detail";
    public static final String HOMEWORK_TEMPLATE_WRITE = "campus:homework-template:write";
    public static final String HOMEWORK_TEMPLATE_DELETE = "campus:homework-template:delete";

    /** 作业发布、答案发布以及班级课程联动接口权限。 */
    public static final String HOMEWORK_LIST = "campus:homework:list";
    public static final String HOMEWORK_DETAIL = "campus:homework:detail";
    public static final String HOMEWORK_OPTIONS = "campus:homework:options";
    public static final String HOMEWORK_PREPARE = "campus:homework:prepare";
    public static final String HOMEWORK_CREATE = "campus:homework:create";
    public static final String HOMEWORK_ANSWER = "campus:homework:answer";
    public static final String HOMEWORK_DELETE = "campus:homework:delete";

    /** 考试题库、试卷、考试安排与阅卷权限。 */
    public static final String EXAM_READ = "exam:management:read";
    public static final String EXAM_QUESTION_READ = "exam:question:read";
    public static final String EXAM_QUESTION_WRITE = "exam:question:write";
    public static final String EXAM_QUESTION_DELETE = "exam:question:delete";
    public static final String EXAM_PAPER_READ = "exam:paper:read";
    public static final String EXAM_PAPER_WRITE = "exam:paper:write";
    public static final String EXAM_PAPER_DELETE = "exam:paper:delete";
    public static final String EXAM_SCHEDULE_READ = "exam:schedule:read";
    public static final String EXAM_SCHEDULE_WRITE = "exam:schedule:write";
    public static final String EXAM_SCHEDULE_DELETE = "exam:schedule:delete";
    public static final String EXAM_GRADE = "exam:grade:write";

    /** 订单产品、预支付单、支付流水和退款权限。 */
    public static final String ORDER_READ = "order:management:read";
    public static final String ORDER_WRITE = "order:management:write";
    public static final String ORDER_DELETE = "order:management:delete";
    public static final String ORDER_REFUND = "order:management:refund";

    /** 学生档案、账号状态和人工分班权限。 */
    public static final String STUDENT_READ = "student:management:read";
    public static final String STUDENT_ASSIGN_CLASS = "student:management:assign-class";
    public static final String STUDENT_WRITE = "student:management:write";
    /** AI 知识库、知识文档与 LlamaIndex 入库权限。 */
    public static final String KNOWLEDGE_BASE_READ = "knowledge:base:read";
    public static final String KNOWLEDGE_BASE_WRITE = "knowledge:base:write";
    public static final String KNOWLEDGE_BASE_DELETE = "knowledge:base:delete";
    public static final String KNOWLEDGE_DOCUMENT_READ = "knowledge:document:read";
    public static final String KNOWLEDGE_DOCUMENT_INDEX = "knowledge:document:index";
    public static final String KNOWLEDGE_DOCUMENT_DELETE = "knowledge:document:delete";
    /** 管理端知识库检索调试接口权限。 */
    public static final String KNOWLEDGE_SEARCH_EXECUTE = "knowledge:search:execute";
    private PermissionCodes() {
    }
}
