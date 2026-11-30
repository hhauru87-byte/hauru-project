package com.lzh.models.aichat;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 内部工具业务。
 *
 * <p>Python 只负责让大模型选择工具；学生身份、班级归属和实时课表始终由 Java 校验并查询。</p>
 */
@Service
public class AiInternalToolService {

    private final JdbcTemplate jdbc;
    private final AiChatPythonProperties properties;

    public AiInternalToolService(JdbcTemplate jdbc, AiChatPythonProperties properties) {
        this.jdbc = jdbc;
        this.properties = properties;
    }

    /** 校验 Java 与 Python 之间的共享令牌，防止浏览器绕过学生登录直接调用内部接口。 */
    public void verifyInternalToken(String actualToken) {
        String expectedToken = properties.getInternalToken();
        if (!StringUtils.hasText(expectedToken) || !StringUtils.hasText(actualToken)
                || !MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                actualToken.getBytes(StandardCharsets.UTF_8))) {
            throw BusinessException.of(CommonCode.FORBIDDEN, "内部工具调用凭证无效");
        }
    }

    /**
     * 查询当前学生指定日期的真实课表。
     *
     * <p>studentId 由 Java 学生登录上下文传给 Python，再由 Python 原样带回；
     * 模型生成的参数中不允许包含 studentId。</p>
     */
    public Map<String, Object> studentDaySchedule(Long studentId, LocalDate queryDate) {
        if (studentId == null || studentId <= 0 || queryDate == null) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "学生ID和查询日期不能为空");
        }

        List<Map<String, Object>> students = jdbc.queryForList("""
                select s.id student_id,s.class_id,s.status,
                       c.class_period,c.course_id,co.course_name
                from student s
                left join sys_class c on c.id=s.class_id
                left join sys_course co on co.id=c.course_id
                where s.id=? limit 1
                """, studentId);
        if (students.isEmpty()) return notFound(queryDate, "学生不存在");

        Map<String, Object> student = students.get(0);
        if (!"ACTIVE".equalsIgnoreCase(text(student.get("status")))) {
            return notFound(queryDate, "学生账号未启用");
        }
        Long classId = number(student.get("class_id"));
        if (classId == null) return notFound(queryDate, "学生尚未分班，暂时无法查询课表");

        List<Map<String, Object>> schedules = jdbc.queryForList("""
                select sc.id schedule_id,sc.class_id,sc.schedule_date,sc.teacher_id,
                       coalesce(u.real_name,u.nickname,u.username) teacher_name,
                       sc.course_detail_id,cd.stage_name,cd.day_number,
                       sc.course_content,sc.class_type
                from sys_class_schedule sc
                left join sys_user u on u.id=sc.teacher_id
                left join sys_course_detail cd on cd.id=sc.course_detail_id
                where sc.class_id=? and sc.schedule_date=?
                order by sc.id limit 1
                """, classId, queryDate);
        if (schedules.isEmpty()) {
            Map<String, Object> result = notFound(queryDate, "这一天没有查询到课表安排");
            result.put("classId", classId);
            result.put("classPeriod", student.get("class_period"));
            result.put("courseId", student.get("course_id"));
            result.put("courseName", student.get("course_name"));
            return result;
        }

        Map<String, Object> schedule = schedules.get(0);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("found", true);
        result.put("studentId", studentId);
        result.put("classId", classId);
        result.put("classPeriod", student.get("class_period"));
        result.put("courseId", student.get("course_id"));
        result.put("courseName", student.get("course_name"));
        result.put("scheduleId", schedule.get("schedule_id"));
        result.put("scheduleDate", queryDate.toString());
        result.put("teacherId", schedule.get("teacher_id"));
        result.put("teacherName", schedule.get("teacher_name"));
        result.put("courseDetailId", schedule.get("course_detail_id"));
        result.put("stageName", schedule.get("stage_name"));
        result.put("dayNumber", schedule.get("day_number"));
        result.put("courseContent", schedule.get("course_content"));
        String classType = text(schedule.get("class_type"));
        result.put("classType", classType);
        result.put("classTypeDesc", classTypeDescription(classType));
        result.put("message", "课表查询成功");
        return result;
    }

    private Map<String, Object> notFound(LocalDate queryDate, String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("found", false);
        result.put("scheduleDate", queryDate.toString());
        result.put("message", message);
        return result;
    }

    private String classTypeDescription(String classType) {
        return switch (classType == null ? "" : classType.toUpperCase()) {
            case "CLASS" -> "上课";
            case "SELF_STUDY" -> "自习";
            case "REST" -> "休息";
            case "HOLIDAY" -> "节假日";
            default -> "其他安排";
        };
    }

    private Long number(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
