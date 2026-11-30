package com.lzh.models.student;

import cn.hutool.core.util.IdUtil;
import cn.hutool.jwt.JWTUtil;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.comon.upload.pojo.TosDownloadedObject;
import com.lzh.comon.upload.pojo.DownloadPresignRes;
import com.lzh.comon.upload.pojo.UploadPresignRes;
import com.lzh.comon.util.RedisUtil;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import com.lzh.models.order.OrderPaymentService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 学生门户业务服务。
 *
 * <p>所有查询都以当前 Token 中的学生 ID 为入口，再约束班级、作业或考试归属，
 * 前端传入的业务 ID 不能越权访问其他学生的数据。</p>
 */
@Service
public class StudentPortalService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Set<String> OBJECTIVE_TYPES = Set.of("SINGLE", "MULTIPLE", "JUDGE");

    private final JdbcTemplate jdbc;
    private final RedisUtil redisUtil;
    private final TosPreSignedUrlService tosService;
    private final OrderPaymentService orderPaymentService;

    public StudentPortalService(JdbcTemplate jdbc, RedisUtil redisUtil, TosPreSignedUrlService tosService,
                                OrderPaymentService orderPaymentService) {
        this.jdbc = jdbc;
        this.redisUtil = redisUtil;
        this.tosService = tosService;
        this.orderPaymentService = orderPaymentService;
    }

    /** 学生使用报名手机号和密码登录；当前项目密码字段沿用已有明文数据。 */
    public Map<String, Object> login(StudentPortalModels.LoginReq req) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select id,student_name,student_phone,password,status
                from student where student_phone=? limit 1
                """, req.getPhone().trim());
        if (rows.isEmpty()) {
            // 尚未建档的报名学生可凭手机号进入缴费或支付后完善资料流程。
            Map<String, Object> paymentState = orderPaymentService.loginPaymentState(req.getPhone().trim());
            if (!paymentState.isEmpty()) return paymentState;
            throw BusinessException.of(CommonCode.USER_NOT_EXIST, "未找到学生账号或待支付订单");
        }
        Map<String, Object> student = rows.get(0);
        if (!"ACTIVE".equalsIgnoreCase(text(student.get("status")))) {
            throw BusinessException.of(CommonCode.USER_NOT_ACTIVE, "学生账号已停用");
        }
        if (!text(student.get("password")).equals(req.getPassword())) {
            throw BusinessException.of(CommonCode.USER_NOT_EXIST, "手机号或密码不正确");
        }
        Long studentId = number(student.get("id")).longValue();
        long expiresAt = System.currentTimeMillis() + StudentAuthConstants.TOKEN_TTL.toMillis();
        Map<String, Object> payload = new HashMap<>();
        payload.put(JwtConstants.JWT_CLAIM_USER_ID, studentId);
        payload.put(JwtConstants.JWT_CLAIM_EXPIRE_TIME, expiresAt);
        payload.put(JwtConstants.JWT_CLAIM_ID, IdUtil.simpleUUID());
        payload.put(StudentAuthConstants.ACTOR_CLAIM, StudentAuthConstants.ACTOR_STUDENT);
        String token = JWTUtil.createToken(payload, JwtConstants.JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        String signSecret = createSignSecret();
        redisUtil.set(StudentAuthConstants.TOKEN_KEY_PREFIX + studentId, token, StudentAuthConstants.TOKEN_TTL);
        redisUtil.set(StudentAuthConstants.SIGN_SECRET_KEY_PREFIX + studentId, signSecret, StudentAuthConstants.TOKEN_TTL);

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", studentId);
        profile.put("name", student.get("student_name"));
        profile.put("phone", student.get("student_phone"));
        profile.put("mustChangePassword", text(student.get("password")).equals(text(student.get("student_phone"))));
        Map<String, Object> result = new LinkedHashMap<>();
        // 支付模块本阶段不接入，数据库中已存在的学生直接进入学习中心。
        result.put("needPay", false);
        result.put("needCompleteProfile", false);
        result.put("token", token);
        result.put("signSecret", signSecret);
        result.put("student", profile);
        return result;
    }

    /**
     * 修改当前学生的登录密码。
     *
     * <p>支付后系统使用手机号生成一次性默认密码。学生首次登录时必须修改，
     * 修改成功后清除强制改密标记；后续也可以从个人中心再次修改。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(StudentPortalModels.ChangePasswordReq req) {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select student_phone,password from student where id=? limit 1", studentId);
        if (rows.isEmpty()) {
            throw BusinessException.of(CommonCode.USER_DETAIL_NOT_FOUND, "学生不存在");
        }
        Map<String, Object> student = rows.get(0);
        String oldPassword = text(student.get("password"));
        if (!oldPassword.equals(req.getOldPassword())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "原密码不正确");
        }
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "两次输入的新密码不一致");
        }
        if (oldPassword.equals(req.getNewPassword())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "新密码不能与原密码相同");
        }
        if (text(student.get("student_phone")).equals(req.getNewPassword())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "新密码不能继续使用手机号");
        }
        jdbc.update("update student set password=?,updated_at=now() where id=?",
                req.getNewPassword(), studentId);
    }
    /** 汇总学生首页资料、班级课程、学习进度和待办数量，替代前端演示数据。 */
    public Map<String, Object> dashboard() {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select s.id,s.student_name,s.student_phone,s.class_id,s.teaching_mode,
                       c.class_period,c.course_id,co.course_name,ca.campus_location,
                       coalesce(nullif(t.real_name,''),t.nickname,t.username) head_teacher_name
                from student s left join sys_class c on c.id=s.class_id
                left join sys_course co on co.id=c.course_id left join sys_campus ca on ca.id=c.campus_id
                left join sys_user t on t.id=c.head_teacher_id where s.id=?
                """, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.USER_DETAIL_NOT_FOUND, "学生不存在");
        Map<String, Object> row = rows.get(0);
        Long homeworkTotal = jdbc.queryForObject("""
                select count(*) from homework h join student s on s.class_id=h.class_id
                where s.id=? and h.start_time<=now()
                """, Long.class, studentId);
        Long homeworkPending = jdbc.queryForObject("""
                select count(*) from homework h join student s on s.class_id=h.class_id
                left join homework_submission hs on hs.homework_id=h.id and hs.student_id=s.id
                where s.id=? and h.start_time<=now() and hs.id is null
                """, Long.class, studentId);
        Long upcomingExams = jdbc.queryForObject("""
                select count(*) from exam e join student s on s.class_id=e.class_id
                left join student_exam_record r on r.exam_id=e.id and r.student_id=s.id
                where s.id=? and e.end_time>=now() and (r.id is null or r.status='IN_PROGRESS')
                """, Long.class, studentId);
        Map<String, Object> plan = learningPlanCurrent();
        int totalDays = numberOrZero(plan.get("totalDays"));
        int currentDay = numberOrZero(plan.get("currentDayIndex"));
        int progress = totalDays == 0 ? 0 : Math.min(100, Math.round(currentDay * 100f / totalDays));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentName", row.get("student_name")); result.put("studentPhone", row.get("student_phone"));
        result.put("classId", row.get("class_id")); result.put("classPeriod", row.get("class_period"));
        result.put("courseId", row.get("course_id")); result.put("courseName", row.get("course_name"));
        result.put("campusLocation", row.get("campus_location")); result.put("teachingMode", row.get("teaching_mode"));
        result.put("headTeacherName", row.get("head_teacher_name")); result.put("homeworkTotal", homeworkTotal);
        result.put("pendingHomeworks", homeworkPending); result.put("upcomingExams", upcomingExams);
        result.put("learningProgress", progress); result.put("learningPlan", plan);
        return result;
    }
    /** 查询当前学生所在班级已经发布的作业，并合并该学生自己的提交与批改结果。 */
    public PageResult<Map<String, Object>> homeworks(int pageNum, int pageSize) {
        Long studentId = StudentContext.requireStudentId();
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        Long total = jdbc.queryForObject("""
                select count(*) from homework h join student s on s.class_id=h.class_id
                where s.id=? and h.start_time<=now()
                """, Long.class, studentId);
        if (total == null || total == 0) return new PageResult<>(safePage, safeSize, 0L, List.of());
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select h.id,h.title,h.homework_date,h.class_content,h.deadline,
                       h.content_file_name,h.content_object_key,h.answer_student_visible,
                       h.answer_file_name,h.answer_object_key,
                       hs.id submission_id,hs.content_file_name submission_file_name,
                       hs.submit_time,hs.late_submitted,hs.score,hs.teacher_remark
                from homework h join student s on s.class_id=h.class_id
                left join homework_submission hs on hs.homework_id=h.id and hs.student_id=s.id
                where s.id=? and h.start_time<=now()
                order by h.homework_date desc,h.id desc limit ? offset ?
                """, studentId, safeSize, (safePage - 1) * safeSize);
        return new PageResult<>(safePage, safeSize, total, rows.stream().map(this::homeworkView).toList());
    }

    /** 为当前学生有权查看的作业正文、答案或自己的提交生成短期下载地址。 */
    public Map<String, Object> homeworkDownload(Long homeworkId, String type, boolean submission) {
        HomeworkFileRef file = requireHomeworkFile(homeworkId, type, submission);
        DownloadPresignRes signed = tosService.createDownloadUrl(file.objectKey());
        return Map.of("fileName", file.fileName(), "downloadUrl", signed.getDownloadUrl(),
                "expires", signed.getExpires());
    }

    /**
     * 读取当前学生有权查看的文件内容，由 Controller 以同源响应返回浏览器。
     *
     * @param homeworkId 作业 ID
     * @param type CONTENT、ANSWER 或 SUBMISSION
     * @return 文件名、内容类型和文件字节
     */
    public HomeworkPreviewFile homeworkPreview(Long homeworkId, String type) {
        boolean submission = "SUBMISSION".equalsIgnoreCase(type);
        HomeworkFileRef file = requireHomeworkFile(homeworkId, type, submission);
        TosDownloadedObject downloaded = tosService.downloadObject(file.objectKey());
        return new HomeworkPreviewFile(
                file.fileName(), downloaded.getContentType(), downloaded.getContent());
    }

    /** 查询文件并完成班级、答案可见性或本人提交权限校验。 */
    private HomeworkFileRef requireHomeworkFile(Long homeworkId, String type, boolean submission) {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows;
        if (submission) {
            rows = jdbc.queryForList("""
                    select hs.content_object_key object_key,hs.content_file_name file_name
                    from homework_submission hs join homework h on h.id=hs.homework_id
                    join student s on s.id=hs.student_id and s.class_id=h.class_id
                    where hs.homework_id=? and hs.student_id=?
                    """, homeworkId, studentId);
        } else {
            rows = jdbc.queryForList("""
                    select h.content_object_key,h.content_file_name,h.answer_object_key,h.answer_file_name,
                           h.answer_student_visible
                    from homework h join student s on s.class_id=h.class_id
                    where h.id=? and s.id=? and h.start_time<=now()
                    """, homeworkId, studentId);
        }
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.HOMEWORK_NOT_FOUND, "作业或文件不存在");
        Map<String, Object> row = rows.get(0);
        String fileType = type == null ? "CONTENT" : type.trim().toUpperCase(Locale.ROOT);
        String objectKey;
        String fileName;
        if (submission) {
            objectKey = text(row.get("object_key"));
            fileName = text(row.get("file_name"));
        } else if ("ANSWER".equals(fileType)) {
            if (!bool(row.get("answer_student_visible")) || !StringUtils.hasText(text(row.get("answer_object_key")))) {
                throw BusinessException.of(CommonCode.FORBIDDEN, "老师尚未公布参考答案");
            }
            objectKey = text(row.get("answer_object_key"));
            fileName = text(row.get("answer_file_name"));
        } else if ("CONTENT".equals(fileType)) {
            objectKey = text(row.get("content_object_key"));
            fileName = text(row.get("content_file_name"));
        } else {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "文件类型只支持 CONTENT 或 ANSWER");
        }
        return new HomeworkFileRef(objectKey, fileName);
    }

    /** 已完成权限校验的 TOS 文件定位信息。 */
    private record HomeworkFileRef(String objectKey, String fileName) {
    }

    /** 返回给 Controller 的作业预览文件。 */
    public record HomeworkPreviewFile(String fileName, String contentType, byte[] content) {
    }

    /** 保存或替换当前学生的作业提交，目录归属由后端再次校验。 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitHomework(Long homeworkId, StudentPortalModels.HomeworkSubmitReq req) {
        Long studentId = StudentContext.requireStudentId();
        Map<String, Object> homework = requiredHomework(homeworkId, studentId);
        String requiredPrefix = "homework/submission/" + studentId + "/" + homeworkId + "/";
        if (!req.getObjectKey().startsWith(requiredPrefix)) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID, "提交文件目录与当前学生或作业不匹配");
        }
        LocalDateTime now = LocalDateTime.now();
        boolean late = now.isAfter(localDateTime(homework.get("deadline")));
        jdbc.update("""
                insert into homework_submission(homework_id,student_id,class_id,content_object_key,content_file_name,
                                                submit_time,late_submitted,created_at,updated_at)
                values(?,?,?,?,?,?,?,now(),now())
                on duplicate key update content_object_key=values(content_object_key),
                    content_file_name=values(content_file_name),submit_time=values(submit_time),
                    late_submitted=values(late_submitted),score=null,teacher_remark=null,updated_at=now()
                """, homeworkId, studentId, number(homework.get("class_id")).longValue(), req.getObjectKey().trim(),
                req.getFileName().trim(), Timestamp.valueOf(now), late);
        Long id = jdbc.queryForObject("select id from homework_submission where homework_id=? and student_id=?",
                Long.class, homeworkId, studentId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("homeworkId", homeworkId);
        result.put("contentFileName", req.getFileName().trim());
        result.put("submitTime", now);
        result.put("lateSubmitted", late);
        return result;
    }

    /** 学生上传只能进入自己的作业、简历或真实面试录音目录。 */
    public UploadPresignRes presignUpload(StudentPortalModels.UploadReq req) {
        Long studentId = StudentContext.requireStudentId();
        String key = req.getObjectKey();
        boolean owned = key.startsWith("homework/submission/" + studentId + "/")
                || key.startsWith(TosPreSignedUrlService.STUDENT_RESUME_PREFIX + studentId + "/")
                || key.startsWith(TosPreSignedUrlService.STUDENT_INTERVIEW_RECORDING_PREFIX + studentId + "/")
                || key.startsWith(TosPreSignedUrlService.STUDENT_INTERVIEW_ANSWER_PREFIX + studentId + "/");
        if (!owned) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID, "只能上传到当前学生的专属目录");
        }
        return tosService.createUploadUrl(key, req.getContentType());
    }

    /** 返回当前学生班级的考试，并根据时间窗口和答题记录计算可操作状态。 */
    public PageResult<Map<String, Object>> exams(int pageNum, int pageSize) {
        Long studentId = StudentContext.requireStudentId();
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        Long total = jdbc.queryForObject("""
                select count(*) from exam e join student s on s.class_id=e.class_id where s.id=?
                """, Long.class, studentId);
        if (total == null || total == 0) return new PageResult<>(safePage, safeSize, 0L, List.of());
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select e.id,e.paper_id,p.paper_name,p.total_score,e.class_id,c.class_period,p.course_id,p.stage_name,
                       e.start_time,e.end_time,e.duration_minutes,cast(e.invigilator_user_id as unsigned) invigilator_user_id,
                       coalesce(nullif(u.real_name,''),u.nickname,u.username) invigilator_name,
                       r.id record_id,r.status record_status,r.grading_status,r.start_time record_start_time,
                       r.deadline_time,r.submit_time,r.score
                from exam e join student s on s.class_id=e.class_id join exam_paper p on p.id=e.paper_id
                join sys_class c on c.id=e.class_id
                left join sys_user u on u.id=cast(e.invigilator_user_id as unsigned)
                left join student_exam_record r on r.exam_id=e.id and r.student_id=s.id
                where s.id=? order by e.start_time desc,e.id desc limit ? offset ?
                """, studentId, safeSize, (safePage - 1) * safeSize);
        return new PageResult<>(safePage, safeSize, total, rows.stream().map(this::examView).toList());
    }

    /** 创建考试记录；重复点击开始考试时返回同一份未超时记录。 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> startExam(Long examId) {
        Long studentId = StudentContext.requireStudentId();
        Map<String, Object> exam = requiredExamForStudent(examId, studentId, true);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime examStart = localDateTime(exam.get("start_time"));
        LocalDateTime examEnd = localDateTime(exam.get("end_time"));
        if (now.isBefore(examStart) || now.isAfter(examEnd)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "当前不在考试开放时间内");
        }
        List<Map<String, Object>> records = jdbc.queryForList(
                "select * from student_exam_record where exam_id=? and student_id=? for update", examId, studentId);
        if (!records.isEmpty()) {
            Map<String, Object> record = records.get(0);
            String status = text(record.get("status"));
            LocalDateTime deadline = localDateTime(record.get("deadline_time"));
            if ("SUBMITTED".equals(status)) throw BusinessException.of(CommonCode.PARAM_ERROR, "该考试已经交卷");
            if (!"IN_PROGRESS".equals(status) || !now.isBefore(deadline)) {
                jdbc.update("update student_exam_record set status='TIMEOUT',updated_at=now() where id=?", record.get("id"));
                throw BusinessException.of(CommonCode.PARAM_ERROR, "该考试答题时间已结束");
            }
            return startResult(record, exam);
        }
        LocalDateTime personalDeadline = now.plusMinutes(number(exam.get("duration_minutes")).longValue());
        if (personalDeadline.isAfter(examEnd)) personalDeadline = examEnd;
        KeyHolder holder = new GeneratedKeyHolder();
        LocalDateTime finalDeadline = personalDeadline;
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    insert into student_exam_record(exam_id,student_id,start_time,deadline_time,status,grading_status,created_at,updated_at)
                    values(?,?,?,?,'IN_PROGRESS','PENDING',now(),now())
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, examId);
            statement.setLong(2, studentId);
            statement.setTimestamp(3, Timestamp.valueOf(now));
            statement.setTimestamp(4, Timestamp.valueOf(finalDeadline));
            return statement;
        }, holder);
        Map<String, Object> record = new HashMap<>();
        record.put("id", holder.getKey().longValue());
        record.put("start_time", now);
        record.put("deadline_time", finalDeadline);
        record.put("status", "IN_PROGRESS");
        return startResult(record, exam);
    }

    /** 返回考试题目但绝不下发正确答案和解析。 */
    public Map<String, Object> examPaper(Long recordId) {
        Long studentId = StudentContext.requireStudentId();
        Map<String, Object> record = requiredRecord(recordId, studentId, false);
        if (!"IN_PROGRESS".equals(text(record.get("record_status")))) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "考试不在答题状态");
        }
        if (!LocalDateTime.now().isBefore(localDateTime(record.get("deadline_time")))) {
            jdbc.update("update student_exam_record set status='TIMEOUT',updated_at=now() where id=?", recordId);
            throw BusinessException.of(CommonCode.PARAM_ERROR, "考试答题时间已结束");
        }
        List<Map<String, Object>> questions = paperQuestions(number(record.get("paper_id")).longValue(), false, null);
        Map<String, Object> result = basePaper(record);
        result.put("recordStatus", record.get("record_status"));
        result.put("gradingStatus", record.get("grading_status"));
        result.put("questions", questions);
        return result;
    }

    /** 一次性交卷并自动批改客观题；主观题保留待教师阅卷状态。 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitExam(Long recordId, StudentPortalModels.ExamSubmitReq req) {
        Long studentId = StudentContext.requireStudentId();
        Map<String, Object> record = requiredRecord(recordId, studentId, true);
        if (!"IN_PROGRESS".equals(text(record.get("record_status")))) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "当前考试已经交卷或结束");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(localDateTime(record.get("deadline_time")))) {
            jdbc.update("update student_exam_record set status='TIMEOUT',updated_at=now() where id=?", recordId);
            throw BusinessException.of(CommonCode.PARAM_ERROR, "已超过交卷截止时间");
        }
        Long paperId = number(record.get("paper_id")).longValue();
        List<Map<String, Object>> questions = paperQuestions(paperId, true, null);
        Map<Long, String> submitted = new HashMap<>();
        for (StudentPortalModels.ExamAnswerReq answer : req.getAnswers()) {
            if (submitted.put(answer.getQuestionId(), answer.getAnswerContent()) != null) {
                throw BusinessException.of(CommonCode.PARAM_ERROR, "同一道题不能重复提交");
            }
        }
        Set<Long> paperQuestionIds = new HashSet<>();
        BigDecimal autoScore = BigDecimal.ZERO;
        boolean hasSubjective = false;
        for (Map<String, Object> question : questions) {
            Long questionId = number(question.get("questionId")).longValue();
            paperQuestionIds.add(questionId);
            String type = text(question.get("questionType"));
            String answer = submitted.get(questionId);
            BigDecimal questionScore = decimal(question.get("questionScore"));
            Boolean correct = null;
            BigDecimal score = null;
            if (OBJECTIVE_TYPES.contains(type)) {
                correct = answerMatches(type, answer, text(question.get("correctAnswer")));
                score = correct ? questionScore : BigDecimal.ZERO;
                autoScore = autoScore.add(score);
            } else {
                hasSubjective = true;
            }
            jdbc.update("""
                    insert into student_exam_answer(record_id,exam_id,paper_id,question_id,question_type,question_score,
                                                    answer_content,correct,score,created_at,updated_at)
                    values(?,?,?,?,?,?,?,?,?,now(),now())
                    """, recordId, record.get("exam_id"), paperId, questionId, type, questionScore,
                    answer, correct, score);
        }
        if (!paperQuestionIds.containsAll(submitted.keySet())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "提交内容包含不属于当前试卷的题目");
        }
        String gradingStatus = hasSubjective ? "PENDING" : "COMPLETED";
        jdbc.update("""
                update student_exam_record set submit_time=?,status='SUBMITTED',grading_status=?,score=?,updated_at=now()
                where id=?
                """, Timestamp.valueOf(now), gradingStatus, autoScore, recordId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recordId", recordId);
        result.put("examId", record.get("exam_id"));
        result.put("status", "SUBMITTED");
        result.put("gradingStatus", gradingStatus);
        result.put("submitTime", now);
        result.put("score", autoScore);
        return result;
    }

    /** 查询本人交卷详情；是否展示标准答案由管理端“答案可见”开关决定。 */
    public Map<String, Object> examSubmission(Long recordId) {
        Long studentId = StudentContext.requireStudentId();
        Map<String, Object> record = requiredRecord(recordId, studentId, false);
        if (!"SUBMITTED".equals(text(record.get("record_status")))) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "考试尚未交卷，不能查看结果");
        }
        boolean visible = bool(record.get("answer_visible"));
        Long paperId = number(record.get("paper_id")).longValue();
        List<Map<String, Object>> questions = paperQuestions(paperId, true, recordId);
        if (!visible) {
            questions.forEach(item -> {
                item.remove("correctAnswer");
                item.remove("analysisContent");
                item.remove("correct");
                item.remove("score");
            });
        }
        Map<String, Object> result = basePaper(record);
        result.put("score", record.get("score"));
        result.put("recordStatus", record.get("record_status"));
        result.put("gradingStatus", record.get("grading_status"));
        result.put("answerVisible", visible);
        result.put("submitTime", value(record.get("submit_time")));
        result.put("questions", questions);
        return result;
    }

    /** 查询当前生效的学习计划摘要。 */
    public Map<String, Object> learningPlanCurrent() {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select p.id,p.start_date,p.status,c.course_name,
                       count(cal.id) total_days,max(cal.study_date) end_date,
                       max(case when cal.study_date=current_date then cal.day_index end) current_day_index,
                       max(case when cal.study_date=current_date then cal.stage_name end) today_stage_name
                from student_learning_plan p join sys_course c on c.id=p.course_id
                left join student_learning_calendar cal on cal.plan_id=p.id and cal.student_id=p.student_id
                where p.student_id=? and upper(p.status)='ACTIVE'
                group by p.id order by p.id desc limit 1
                """, studentId);
        if (rows.isEmpty()) return Map.of("hasPlan", false, "totalDays", 0, "status", "NONE");
        Map<String, Object> row = rows.get(0);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hasPlan", true);
        result.put("id", row.get("id"));
        result.put("courseName", row.get("course_name"));
        result.put("startDate", value(row.get("start_date")));
        result.put("endDate", value(row.get("end_date")));
        result.put("totalDays", row.get("total_days"));
        result.put("currentDayIndex", row.get("current_day_index"));
        result.put("todayStageName", row.get("today_stage_name"));
        result.put("status", row.get("status"));
        return result;
    }

    /** 查询当前计划的完整日历，供学生首页和学习计划页展示。 */
    public List<Map<String, Object>> learningCalendar() {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select cal.study_date,cal.stage_name,cal.day_index,cal.status
                from student_learning_calendar cal join student_learning_plan p on p.id=cal.plan_id
                where cal.student_id=? and p.student_id=? and upper(p.status)='ACTIVE'
                order by p.id desc,cal.study_date
                """, studentId, studentId);
        return rows.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("studyDate", value(row.get("study_date")));
            item.put("stageName", row.get("stage_name"));
            item.put("dayIndex", row.get("day_index"));
            item.put("status", row.get("status"));
            return item;
        }).toList();
    }

    private Map<String, Object> homeworkView(Map<String, Object> row) {
        boolean answerVisible = bool(row.get("answer_student_visible"));
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", row.get("id")); item.put("title", row.get("title"));
        item.put("homeworkDate", value(row.get("homework_date")));
        item.put("classContent", row.get("class_content")); item.put("deadline", value(row.get("deadline")));
        item.put("contentFileName", row.get("content_file_name")); item.put("contentObjectKey", row.get("content_object_key"));
        item.put("answerVisible", answerVisible);
        if (answerVisible) { item.put("answerFileName", row.get("answer_file_name")); item.put("answerObjectKey", row.get("answer_object_key")); }
        boolean submitted = row.get("submission_id") != null;
        item.put("submitted", submitted);
        if (submitted) {
            item.put("submissionFileName", row.get("submission_file_name")); item.put("submitTime", value(row.get("submit_time")));
            item.put("lateSubmitted", bool(row.get("late_submitted"))); item.put("score", row.get("score"));
            item.put("teacherRemark", row.get("teacher_remark"));
        }
        return item;
    }

    private Map<String, Object> examView(Map<String, Object> row) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = localDateTime(row.get("start_time"));
        LocalDateTime end = localDateTime(row.get("end_time"));
        String recordStatus = text(row.get("record_status"));
        String status;
        String statusText;
        boolean canStart = false;
        if ("SUBMITTED".equals(recordStatus)) { status = "SUBMITTED"; statusText = "已交卷"; }
        else if ("TIMEOUT".equals(recordStatus)) { status = "TIMEOUT"; statusText = "已超时"; }
        else if ("IN_PROGRESS".equals(recordStatus) && row.get("deadline_time") != null
                && now.isBefore(localDateTime(row.get("deadline_time")))) { status = "IN_PROGRESS"; statusText = "答题中"; canStart = true; }
        else if (now.isBefore(start)) { status = "NOT_STARTED"; statusText = "未开始"; }
        else if (now.isAfter(end)) { status = "ENDED"; statusText = "已结束"; }
        else { status = "AVAILABLE"; statusText = "可参加"; canStart = true; }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", row.get("id")); item.put("paperId", row.get("paper_id")); item.put("paperName", row.get("paper_name"));
        item.put("classId", row.get("class_id")); item.put("classPeriod", row.get("class_period")); item.put("courseId", row.get("course_id"));
        item.put("stageName", row.get("stage_name")); item.put("startTime", value(row.get("start_time"))); item.put("endTime", value(row.get("end_time")));
        item.put("durationMinutes", row.get("duration_minutes")); item.put("invigilatorUserId", row.get("invigilator_user_id"));
        item.put("invigilatorName", row.get("invigilator_name")); item.put("totalScore", row.get("total_score"));
        item.put("recordId", row.get("record_id")); item.put("recordStatus", row.get("record_status")); item.put("gradingStatus", row.get("grading_status"));
        item.put("recordStartTime", value(row.get("record_start_time"))); item.put("deadlineTime", value(row.get("deadline_time")));
        item.put("submitTime", value(row.get("submit_time"))); item.put("score", row.get("score"));
        item.put("examStatus", status); item.put("examStatusText", statusText); item.put("canStart", canStart);
        return item;
    }

    private Map<String, Object> requiredHomework(Long homeworkId, Long studentId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select h.*,s.class_id from homework h join student s on s.class_id=h.class_id
                where h.id=? and s.id=? and h.start_time<=now()
                """, homeworkId, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.HOMEWORK_NOT_FOUND);
        return rows.get(0);
    }

    private Map<String, Object> requiredExamForStudent(Long examId, Long studentId, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select e.*,p.paper_name,p.total_score,p.course_id,p.stage_name,c.class_period
                from exam e join exam_paper p on p.id=e.paper_id join sys_class c on c.id=e.class_id
                join student s on s.class_id=e.class_id where e.id=? and s.id=?
                """ + (lock ? " for update" : ""), examId, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "考试不存在或不属于当前班级");
        return rows.get(0);
    }

    private Map<String, Object> requiredRecord(Long recordId, Long studentId, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select r.id record_id,r.exam_id,r.student_id,r.start_time,r.deadline_time,r.submit_time,
                       r.status record_status,r.grading_status,r.score,e.paper_id,e.class_id,e.answer_visible,
                       p.paper_name,p.total_score,p.course_id,p.stage_name,c.class_period
                from student_exam_record r join exam e on e.id=r.exam_id join exam_paper p on p.id=e.paper_id
                join sys_class c on c.id=e.class_id where r.id=? and r.student_id=?
                """ + (lock ? " for update" : ""), recordId, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "考试记录不存在");
        return rows.get(0);
    }

    private List<Map<String, Object>> paperQuestions(Long paperId, boolean includeAnswers, Long recordId) {
        String sql = """
                select pq.id,pq.question_id,pq.question_score,q.question_type,q.question_content,q.difficulty,
                       q.answer_content,q.analysis_content,a.answer_content student_answer,a.correct,a.score
                from exam_paper_question pq join exam_question q on q.id=pq.question_id
                left join student_exam_answer a on a.question_id=q.id and a.record_id=?
                where pq.paper_id=? order by pq.id
                """;
        List<Map<String, Object>> rows = jdbc.queryForList(sql, recordId == null ? -1L : recordId, paperId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long questionId = number(row.get("question_id")).longValue();
            List<Map<String, Object>> options = jdbc.queryForList("""
                    select id,question_id questionId,option_key optionKey,option_content optionContent
                    from exam_question_option where question_id=? order by sort_order,id
                    """, questionId);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("id")); item.put("questionId", questionId); item.put("questionContent", row.get("question_content"));
            item.put("questionType", row.get("question_type")); item.put("difficulty", row.get("difficulty")); item.put("questionScore", row.get("question_score"));
            item.put("options", options);
            if (includeAnswers) {
                item.put("answerContent", row.get("student_answer")); item.put("correctAnswer", row.get("answer_content"));
                item.put("analysisContent", row.get("analysis_content")); item.put("correct", row.get("correct")); item.put("score", row.get("score"));
            }
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> startResult(Map<String, Object> record, Map<String, Object> exam) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recordId", record.get("id")); result.put("examId", exam.get("id")); result.put("paperId", exam.get("paper_id"));
        result.put("startTime", value(record.get("start_time"))); result.put("deadlineTime", value(record.get("deadline_time")));
        result.put("status", record.get("status"));
        return result;
    }

    private Map<String, Object> basePaper(Map<String, Object> record) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recordId", record.get("record_id")); result.put("examId", record.get("exam_id")); result.put("paperId", record.get("paper_id"));
        result.put("paperName", record.get("paper_name")); result.put("classId", record.get("class_id")); result.put("classPeriod", record.get("class_period"));
        result.put("courseId", record.get("course_id")); result.put("stageName", record.get("stage_name")); result.put("totalScore", record.get("total_score"));
        result.put("startTime", value(record.get("start_time"))); result.put("deadlineTime", value(record.get("deadline_time")));
        return result;
    }

    private boolean answerMatches(String type, String actual, String expected) {
        if ("MULTIPLE".equals(type)) return canonicalAnswers(actual).equals(canonicalAnswers(expected));
        return text(actual).trim().equalsIgnoreCase(text(expected).trim());
    }

    private List<String> canonicalAnswers(String value) {
        if (!StringUtils.hasText(value)) return List.of();
        List<String> answers = new ArrayList<>();
        for (String part : value.replace('，', ',').split(",")) {
            if (StringUtils.hasText(part)) answers.add(part.trim().toUpperCase(Locale.ROOT));
        }
        return answers.stream().distinct().sorted().toList();
    }

    private String createSignSecret() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private Number number(Object value) { return value instanceof Number n ? n : Long.valueOf(text(value)); }
    private int numberOrZero(Object value) { return value == null ? 0 : number(value).intValue(); }
    private BigDecimal decimal(Object value) { return value instanceof BigDecimal b ? b : new BigDecimal(text(value)); }
    private boolean bool(Object value) { return value instanceof Boolean b ? b : value instanceof Number n ? n.intValue() != 0 : Boolean.parseBoolean(text(value)); }
    private Object value(Object value) {
        if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof Date date) return date.toLocalDate();
        return value;
    }
    private LocalDateTime localDateTime(Object value) {
        if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof LocalDateTime dateTime) return dateTime;
        return LocalDateTime.parse(text(value).replace(' ', 'T'));
    }
}
