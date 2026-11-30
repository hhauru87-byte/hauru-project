package com.lzh.models.student.admin;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 管理端学生档案、账号状态和手动分班业务。 */
@Service
public class StudentAdminService {
    private final JdbcTemplate jdbc;
    public StudentAdminService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** 根据 class_id 派生待分班/已分班，避免把分班状态混入账号 status。 */
    public PageResult<Map<String, Object>> students(int pageNum, int pageSize, String keyword,
                                                    String status, String assignmentStatus) {
        int page = Math.max(1, pageNum), size = Math.max(1, Math.min(100, pageSize));
        String word = text(keyword).trim(), like = "%" + word + "%";
        String accountStatus = text(status).trim().toUpperCase(Locale.ROOT);
        String assigned = text(assignmentStatus).trim().toUpperCase(Locale.ROOT);
        String assignmentCondition = "";
        if ("UNASSIGNED".equals(assigned)) assignmentCondition = " and s.class_id is null ";
        if ("ASSIGNED".equals(assigned)) assignmentCondition = " and s.class_id is not null ";
        String where = " where (?='' or s.status=?) and (?='' or s.student_no like ? or s.student_name like ? or s.student_phone like ?) " + assignmentCondition;
        Long total = jdbc.queryForObject("select count(*) from student s" + where, Long.class,
                accountStatus, accountStatus, word, like, like, like);
        List<Map<String, Object>> list = jdbc.queryForList("""
                select s.id,s.student_no studentNo,s.student_name studentName,s.student_phone studentPhone,
                       s.gender,s.education,s.grade_year gradeYear,s.school,s.major,s.teaching_mode teachingMode,
                       s.class_id classId,s.student_tag studentTag,s.status,
                       case when s.class_id is null then 'UNASSIGNED' else 'ASSIGNED' end assignmentStatus,
                       cl.class_period classPeriod,co.course_name courseName,ca.campus_location campusLocation,
                       s.created_at createdAt,s.updated_at updatedAt
                from student s left join sys_class cl on cl.id=s.class_id
                left join sys_course co on co.id=cl.course_id left join sys_campus ca on ca.id=cl.campus_id
                """ + where + " order by (s.class_id is null) desc,s.id desc limit ? offset ?",
                accountStatus, accountStatus, word, like, like, like, size, (page - 1) * size);
        return new PageResult<>(page, size, total == null ? 0L : total, list);
    }

    /** 查询可选班级并附带当前人数；授课方式不匹配的班级不会返回。 */
    public List<Map<String, Object>> classOptions(Long studentId) {
        Map<String, Object> student = one("select id,teaching_mode from student where id=?", studentId);
        return jdbc.queryForList("""
                select cl.id classId,cl.class_period classPeriod,cl.course_id courseId,co.course_name courseName,
                       cl.campus_id campusId,ca.campus_location campusLocation,co.teaching_mode teachingMode,
                       (select count(*) from student member where member.class_id=cl.id) currentStudentCount,
                       (select min(schedule_date) from sys_class_schedule sc where sc.class_id=cl.id) firstScheduleDate
                from sys_class cl join sys_course co on co.id=cl.course_id
                left join sys_campus ca on ca.id=cl.campus_id
                where upper(co.teaching_mode)=upper(?)
                order by currentStudentCount asc,firstScheduleDate desc,cl.id desc
                """, student.get("teaching_mode"));
    }

    /** 锁定学生和班级后写入 student.class_id，防止分配过程中数据被删除。 */
    @Transactional(rollbackFor = Exception.class)
    public void assignClass(Long studentId, Long classId) {
        Map<String, Object> student = one("select id,class_id,teaching_mode from student where id=? for update", studentId);
        if (classId == null) {
            jdbc.update("update student set class_id=null,updated_at=now() where id=?", studentId);
            return;
        }
        Map<String, Object> target = one("""
                select cl.id,co.teaching_mode from sys_class cl join sys_course co on co.id=cl.course_id
                where cl.id=? for update
                """, classId);
        if (!text(student.get("teaching_mode")).equalsIgnoreCase(text(target.get("teaching_mode")))) {
            throw new BusinessException(CommonCode.PARAM_ERROR, "学生授课方式与目标班级不一致");
        }
        jdbc.update("update student set class_id=?,updated_at=now() where id=?", classId, studentId);
    }

    public void changeStatus(Long studentId, String value) {
        String status = text(value).trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ACTIVE", "INACTIVE").contains(status)) {
            throw new BusinessException(CommonCode.PARAM_ERROR, "学生状态只能是 ACTIVE 或 INACTIVE");
        }
        if (jdbc.update("update student set status=?,updated_at=now() where id=?", status, studentId) == 0) {
            throw new BusinessException(CommonCode.USER_DETAIL_NOT_FOUND, "学生不存在");
        }
    }

    private Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        if (rows.isEmpty()) throw new BusinessException(CommonCode.USER_DETAIL_NOT_FOUND, "学生或班级不存在");
        return rows.get(0);
    }
    private String text(Object value) { return value == null ? "" : String.valueOf(value); }
}
