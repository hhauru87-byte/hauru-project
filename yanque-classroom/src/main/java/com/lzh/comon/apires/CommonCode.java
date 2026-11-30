package com.lzh.comon.apires;
import lombok.Getter;

/**
 * 全局通用状态码
 */
@Getter
public enum CommonCode implements IErrorCode {

    // 成功
    SUCCESS(200, "操作成功"),
    // 服务端通用异常
    FAIL(500, "服务器异常，请稍后重试"),
    // 参数校验失败
    PARAM_ERROR(400, "请求参数非法"),
    // 未登录
    UNAUTHORIZED(401, "未登录或登录已过期"),
    // 无权限
    FORBIDDEN(403, "权限不足，禁止访问"),
    // 接口不存在
    NOT_FOUND(404, "请求接口不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),
    PARAM_VALID_FAILED(40001, "请求参数校验失败"),

    USERNAME_OR_PASSWORD_NOT_NULL(10001, "用户名称或者是密码不能为空"),
    USER_NOT_EXIST(10002, "用户名称和用户密码不正确"),
    USER_NOT_ACTIVE(10003, "用户是禁用状态"),
    USER_DETAIL_NOT_FOUND(10004, "用户不存在"),
    USERNAME_ALREADY_EXISTS(10005, "用户名已存在"),
    USER_OPERATION_FAILED(10006, "用户操作失败"),

    TOKEN_NOT_FOUND(11001, "Token不能为空"),
    TOKEN_INVALID(11002, "Token不合法或登录状态已失效"),
    TOKEN_EXPIRED(11003, "Token已过期"),

    SIGN_HEADER_MISSING(12001, "请求签名参数不能为空"),
    SIGN_TIMESTAMP_INVALID(12002, "请求时间戳不合法"),
    SIGN_REQUEST_EXPIRED(12003, "请求签名已过期"),
    SIGN_NONCE_REPEATED(12004, "请求已执行，请勿重复提交"),
    SIGN_SECRET_NOT_FOUND(12005, "请求签名密钥不存在"),
    SIGN_INVALID(12006, "请求签名校验失败"),

    // 基础设施错误码
    CACHE_SERVICE_UNAVAILABLE(15001, "缓存服务暂不可用，请稍后重试"),

    // 角色管理错误码
    ROLE_NOT_FOUND(13001, "角色不存在"),
    ROLE_CODE_EXISTS(13002, "角色编码已存在"),
    ROLE_OPERATION_FAILED(13003, "角色操作失败"),
    ROLE_IN_USE(13004, "角色仍在使用中，不能删除"),

    // 权限管理错误码
    PERMISSION_NOT_FOUND(14001, "权限不存在"),
    PERMISSION_CODE_EXISTS(14002, "权限编码已存在"),
    PERMISSION_OPERATION_FAILED(14003, "权限操作失败"),
    PERMISSION_HAS_CHILDREN(14004, "权限存在子节点，不能删除"),
    PERMISSION_IN_USE(14005, "权限已分配给角色，不能删除"),
    PERMISSION_PARENT_INVALID(14006, "父权限不合法"),

    // 校区管理错误码
    CAMPUS_NOT_FOUND(16001, "校区不存在"),
    CAMPUS_OPERATION_FAILED(16002, "校区操作失败"),
    CAMPUS_IN_USE(16003, "校区仍在使用中，不能删除"),

    // 课程与课程详情错误码
    COURSE_NOT_FOUND(17001, "课程不存在"),
    COURSE_NAME_EXISTS(17002, "课程名称已存在"),
    COURSE_OPERATION_FAILED(17003, "课程操作失败"),
    COURSE_IN_USE(17004, "课程仍在使用中，不能删除"),
    COURSE_DETAIL_NOT_FOUND(17005, "课程详情不存在"),
    COURSE_DETAIL_OPERATION_FAILED(17006, "课程详情操作失败"),
    COURSE_DETAIL_POSITION_INVALID(17007, "课程详情位置不合法"),
    COURSE_MODE_CHANGE_FORBIDDEN(17008, "已有课程详情时不能切换上课方式"),
    COURSE_DETAIL_IN_USE(17009, "课程详情仍在实际课表中使用"),

    // 班级、班级值班、课表生成和阶段讲师分配错误码
    CLASS_NOT_FOUND(18001, "班级不存在"),
    CLASS_OPERATION_FAILED(18002, "班级操作失败"),
    CLASS_RELATION_INVALID(18003, "班级关联数据不合法"),
    CLASS_IN_USE(18004, "班级仍在使用中，不能删除"),
    CLASS_DUTY_NOT_FOUND(18005, "班级值班记录不存在"),
    CLASS_DUTY_DUPLICATE(18006, "该班级当天已有相同类型的值班"),
    CLASS_DUTY_TEACHER_CONFLICT(18007, "讲师在该时间段已有其它值班"),
    CLASS_DUTY_SCHEDULE_MISMATCH(18008, "值班类型与当天课表不匹配"),
    CLASS_SCHEDULE_CONFIG_INVALID(18009, "排课规则配置不合法"),
    CLASS_SCHEDULE_DETAIL_MISSING(18010, "课程详情不完整，无法生成课表"),
    CLASS_SCHEDULE_FIRST_DATE_INVALID(18011, "第一天上课日期不符合排课规则"),
    CLASS_SCHEDULE_EXISTS(18012, "班级已有课表，覆盖前需要确认"),
    CLASS_SCHEDULE_OPERATION_FAILED(18013, "班级课表操作失败"),
    CLASS_SCHEDULE_HAS_DUTIES(18014, "课表已关联值班，不能覆盖或清空"),
    CLASS_TEACHER_INVALID(18015, "讲师不存在或当前不可用"),
    CLASS_TEACHER_SCHEDULE_CONFLICT(18016, "讲师在同一日期已被其它班级占用"),
    CLASS_STAGE_NOT_FOUND(18017, "班级课程阶段不存在"),
    CLASS_COURSE_CHANGE_FORBIDDEN(18018, "已有课表时不能更换课程"),
    CLASS_CAMPUS_CHANGE_FORBIDDEN(18019, "已有值班时不能更换校区"),
    CLASS_SCHEDULE_DATE_NOT_FOUND(18020, "指定日期的课表不存在"),
    CLASS_SCHEDULE_ADJUST_INVALID(18021, "课表动态调整不合法"),
    CLASS_SCHEDULE_ADJUST_HAS_DUTIES(18022, "调整日期及之后已有值班，不能动态重排"),

    // TOS 预签名与课程作业标准错误码
    TOS_CONFIG_MISSING(19001, "TOS配置不完整，请联系管理员"),
    TOS_OBJECT_KEY_INVALID(19002, "对象Key不合法"),
    TOS_FILE_TYPE_INVALID(19003, "文件类型不支持，仅允许常用文档、压缩包和图片"),
    TOS_PRESIGN_FAILED(19004, "生成TOS预签名失败"),
    HOMEWORK_TEMPLATE_NOT_FOUND(19101, "课程作业标准不存在"),
    HOMEWORK_TEMPLATE_DIMENSION_INVALID(19102, "课程作业标准维度不合法"),
    HOMEWORK_TEMPLATE_DUPLICATE(19103, "该课程日期或阶段已配置作业标准"),
    HOMEWORK_TEMPLATE_OPERATION_FAILED(19104, "课程作业标准操作失败"),

    // 作业发布与答案管理错误码
    HOMEWORK_NOT_FOUND(19201, "作业不存在"),
    HOMEWORK_DUPLICATE(19202, "该班级当天已经发布作业"),
    HOMEWORK_LESSON_REQUIRED(19203, "只能在班级正常上课日发布作业"),
    HOMEWORK_TIME_INVALID(19204, "作业截止时间必须晚于开始时间"),
    HOMEWORK_OPERATION_FAILED(19205, "作业操作失败"),
    HOMEWORK_HAS_SUBMISSIONS(19206, "作业已有学生提交，不能删除"),

    // 学生端 AI 问答错误码
    AI_CHAT_SESSION_NOT_FOUND(19301, "AI问答会话不存在或无权访问"),
    AI_CHAT_MESSAGE_INVALID(19302, "AI问答内容不能为空"),
    AI_CHAT_OPERATION_FAILED(19303, "AI问答数据保存失败"),
    AI_CHAT_SERVICE_UNAVAILABLE(19304, "AI服务暂时不可用，请稍后重试"),
    AI_CHAT_SESSION_BUSY(19305, "当前会话正在生成回答，请先停止或稍后再试"),
    AI_CHAT_REQUEST_FINISHED(19306, "本次请求已经结束，请使用新的请求编号重新提问"),
    AI_CHAT_RATE_LIMITED(19307, "提问太频繁了，请稍后再试"),
    AI_CHAT_QUOTA_EXCEEDED(19308, "今日AI问答额度已用完，请明天再试"),
    AI_CHAT_SYSTEM_BUSY(19309, "AI问答任务较多，请稍后再试");

    private final Integer code;
    private final String message;

    CommonCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public Integer getCode() {
        return this.code;
    }

    @Override
    public String getMessage() {
        return this.message;
    }
}
