package com.lzh.models.interview;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.HomeworkFileTypes;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.comon.upload.pojo.TosDownloadedObject;
import com.lzh.models.student.StudentContext;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/** 学生模拟面试主流程；所有查询都使用登录上下文中的学生 ID 校验归属。 */
@Service
public class MockInterviewService {
    private static final long MAX_RESUME_BYTES = 10L * 1024 * 1024;
    private static final int MAX_RESUME_CHARS = 100_000;

    private final JdbcTemplate jdbc;
    private final TosPreSignedUrlService tos;
    private final MockInterviewPythonClient ai;
    private final TransactionTemplate transactions;
    private final boolean voiceEnabled;
    private final DoubaoTtsClient tts;
    private final ConcurrentHashMap<Long, ReentrantLock> sessionLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, ReentrantLock> profileLocks = new ConcurrentHashMap<>();

    public MockInterviewService(JdbcTemplate jdbc, TosPreSignedUrlService tos,
            MockInterviewPythonClient ai, PlatformTransactionManager transactionManager,
            @Value("${interview.voice.enabled:false}") boolean voiceEnabled, DoubaoTtsClient tts) {
        this.jdbc = jdbc;
        this.tos = tos;
        this.ai = ai;
        this.transactions = new TransactionTemplate(transactionManager);
        this.voiceEnabled = voiceEnabled;
        this.tts = tts;
    }

    /** 返回页面能力开关；未配置豆包时文本面试仍然可用。 */
    public Map<String, Object> capabilities() {
        return Map.of(
                "textInterviewEnabled", true,
                "voiceInterviewEnabled", voiceEnabled,
                "voiceAnswerMode", voiceEnabled ? "PUSH_TO_TALK" : "DISABLED",
                "questionPlaybackMode", tts.configured() ? "DOUBAO_TTS" : voiceEnabled ? "BROWSER_TTS" : "TEXT_ONLY",
                "voiceUnavailableReason", voiceEnabled ? "" : "尚未配置豆包 ASR/TTS，当前可使用文本模拟面试");
    }

    /** 保存当前简历元数据并同步解析文本；失败原因会落库供页面明确展示。 */
    public Map<String, Object> saveResume(MockInterviewModels.SaveResumeReq req) {
        Long studentId = StudentContext.requireStudentId();
        String expectedPrefix = TosPreSignedUrlService.STUDENT_RESUME_PREFIX + studentId + "/";
        if (!req.getObjectKey().startsWith(expectedPrefix)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "简历必须位于当前学生专属目录");
        }
        String extension = HomeworkFileTypes.requireExtension(req.getFileName());
        if (!"docx".equals(extension)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "当前环境仅支持 DOCX 简历；PDF/DOC 解析依赖尚未安装");
        }
        if (req.getFileSize() > MAX_RESUME_BYTES) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "简历不能超过10MB");
        }
        jdbc.update("""
                update student set resume_object_key=?,resume_file_name=?,resume_file_size=?,
                    resume_uploaded_at=now(),resume_text=null,resume_parse_status='PARSE_PROCESSING',
                    resume_parse_error_message=null,resume_parsed_at=null,updated_at=now() where id=?
                """, req.getObjectKey(), req.getFileName(), req.getFileSize(), studentId);
        try {
            TosDownloadedObject file = tos.downloadObject(req.getObjectKey());
            String text = normalizeResumeText(parseResume(file.getContent(), extension));
            int updated = jdbc.update("""
                    update student set resume_text=?,resume_parse_status='PARSE_SUCCESS',resume_parsed_at=now(),
                        resume_parse_error_message=null,updated_at=now()
                    where id=? and resume_object_key=?
                    """, text, studentId, req.getObjectKey());
            if (updated == 0) throw new IllegalStateException("简历版本已经变化");
        } catch (RuntimeException error) {
            jdbc.update("""
                    update student set resume_parse_status='PARSE_FAILED',resume_parse_error_message=?,updated_at=now()
                    where id=? and resume_object_key=?
                    """, safeError(error, "简历解析失败"), studentId, req.getObjectKey());
            throw error;
        }
        return resume();
    }

    public Map<String, Object> resume() {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select resume_object_key,resume_file_name,resume_file_size,resume_uploaded_at,
                       resume_parse_status,resume_parse_error_message,resume_parsed_at
                from student where id=?
                """, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "学生不存在");
        return camelResume(rows.get(0));
    }

    /** 使用当前已解析简历创建会话快照，并在事务外完成画像调用。 */
    public Map<String, Object> createSession() {
        Long studentId = StudentContext.requireStudentId();
        ReentrantLock lock = profileLocks.computeIfAbsent(studentId, ignored -> new ReentrantLock());
        if (!lock.tryLock()) throw BusinessException.of(CommonCode.PARAM_ERROR, "候选人画像正在生成，请稍后再试");
        try {
            return createSessionLocked(studentId);
        } finally {
            lock.unlock();
            profileLocks.remove(studentId, lock);
        }
    }

    private Map<String, Object> createSessionLocked(Long studentId) {
        Integer active = jdbc.queryForObject("""
                select count(*) from mock_interview_session where student_id=? and status='IN_PROGRESS'
                """, Integer.class, studentId);
        if (active != null && active > 0) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "请先结束当前正在进行的模拟面试");
        }
        Map<String, Object> student = requiredStudentWithResume(studentId);
        Number id = new SimpleJdbcInsert(jdbc).withTableName("mock_interview_session")
                .usingGeneratedKeyColumns("id").executeAndReturnKey(newSessionParameters(studentId, student, LocalDateTime.now()));
        long sessionId = id.longValue();
        try {
            JSONObject profile = ai.generateProfile(String.valueOf(student.get("resume_text")));
            MockInterviewLifecycle.requireProfileTransition("PROFILE_PROCESSING", "PROFILE_SUCCESS");
            jdbc.update("""
                    update mock_interview_session set profile_json=?,profile_status='PROFILE_SUCCESS',
                        profile_generated_at=now(),profile_error_message=null,updated_at=now()
                    where id=? and profile_status='PROFILE_PROCESSING'
                    """, profile.toJSONString(), sessionId);
        } catch (RuntimeException error) {
            MockInterviewLifecycle.requireProfileTransition("PROFILE_PROCESSING", "PROFILE_FAILED");
            jdbc.update("""
                    update mock_interview_session set profile_status='PROFILE_FAILED',profile_error_message=?,updated_at=now()
                    where id=? and profile_status='PROFILE_PROCESSING'
                    """, safeError(error, "候选人画像生成失败"), sessionId);
            throw BusinessException.of(CommonCode.PARAM_ERROR, "候选人画像生成失败，请稍后重试");
        }
        return session(sessionId);
    }

    /**
     * 组装新会话的完整初始状态。显式写入 version，避免 SimpleJdbcInsert 把空值传给非空字段，
     * 也让会话从创建开始就遵守后续基于 version 的乐观锁约束。
     */
    static MapSqlParameterSource newSessionParameters(Long studentId, Map<String, Object> student, LocalDateTime now) {
        return new MapSqlParameterSource()
                .addValue("student_id", studentId)
                .addValue("resume_object_key", student.get("resume_object_key"))
                .addValue("resume_file_name", student.get("resume_file_name"))
                .addValue("resume_text_snapshot", student.get("resume_text"))
                .addValue("profile_status", "PROFILE_PROCESSING")
                .addValue("status", "PROFILE_READY")
                .addValue("current_question_follow_up_count", 0)
                .addValue("version", 0)
                .addValue("created_at", now)
                .addValue("updated_at", now);
    }

    public Map<String, Object> latestProfile() {
        Long studentId = StudentContext.requireStudentId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select s.id from mock_interview_session s join student st on st.id=s.student_id
                where s.student_id=? and s.resume_object_key=st.resume_object_key
                order by s.id desc limit 1
                """, studentId);
        return rows.isEmpty() ? Map.of("hasSession", false) : session(((Number) rows.get(0).get("id")).longValue());
    }

    /** 生成第一问并把会话从画像就绪推进到进行中。 */
    public Map<String, Object> start(Long sessionId) {
        return withSessionLock(sessionId, () -> {
            Map<String, Object> current = requiredSession(sessionId, false);
            String status = String.valueOf(current.get("status"));
            if ("IN_PROGRESS".equals(status)) return session(sessionId);
            MockInterviewLifecycle.requireSessionTransition(status, "IN_PROGRESS");
            requireProfileSuccess(current);
            Map<String, Object> candidateProfile = profile(current);
            String question = ai.nextQuestion(candidateProfile, List.of(), candidateQuestions(candidateProfile));
            Number version = (Number) current.get("version");
            transactions.executeWithoutResult(ignored -> {
                int updated = jdbc.update("""
                        update mock_interview_session set status='IN_PROGRESS',started_at=coalesce(started_at,now()),
                            current_question=?,version=version+1,updated_at=now()
                        where id=? and student_id=? and status='PROFILE_READY' and version=?
                        """, question, sessionId, StudentContext.requireStudentId(), version.intValue());
                if (updated == 0) throw BusinessException.of(CommonCode.PARAM_ERROR, "面试状态已经变化，请刷新页面");
                insertMessage(sessionId, "ASSISTANT", "start", question);
            });
            return session(sessionId);
        });
    }

    /** 保存一条完整学生回答，再让 AI 结合最近历史生成下一问。 */
    public Map<String, Object> answer(Long sessionId, MockInterviewModels.AnswerReq req) {
        return withSessionLock(sessionId, () -> {
            Map<String, Object> current = requiredSession(sessionId, false);
            if (!"IN_PROGRESS".equals(String.valueOf(current.get("status")))) {
                throw BusinessException.of(CommonCode.PARAM_ERROR, "当前面试不在进行中");
            }
            String requestId = req.getRequestId().trim();
            Integer existing = jdbc.queryForObject("""
                    select count(*) from mock_interview_message
                    where session_id=? and role='STUDENT' and request_id=?
                    """, Integer.class, sessionId, requestId);
            if (existing != null && existing > 0) return session(sessionId);
            List<Map<String, Object>> history = new ArrayList<>(messages(sessionId));
            history.add(Map.of("role", "STUDENT", "content", req.getContent().trim()));
            Map<String, Object> candidateProfile = profile(current);
            String question = ai.nextQuestion(candidateProfile, history, candidateQuestions(candidateProfile));
            Number version = (Number) current.get("version");
            transactions.executeWithoutResult(ignored -> {
                int updated = jdbc.update("""
                        update mock_interview_session set current_question=?,version=version+1,updated_at=now()
                        where id=? and student_id=? and status='IN_PROGRESS' and version=?
                        """, question, sessionId, StudentContext.requireStudentId(), version.intValue());
                if (updated == 0) throw BusinessException.of(CommonCode.PARAM_ERROR, "本轮回答已经提交，请刷新页面");
                insertMessage(sessionId, "STUDENT", requestId, req.getContent().trim());
                insertMessage(sessionId, "ASSISTANT", requestId + ":assistant", question);
            });
            return session(sessionId);
        });
    }

    /** 结束会话并生成一条可由学生和老师共同查看的复盘记录。 */
    public Map<String, Object> finish(Long sessionId) {
        return withSessionLock(sessionId, () -> finishLocked(sessionId));
    }

    private Map<String, Object> finishLocked(Long sessionId) {
        Map<String, Object> current = requiredSession(sessionId, false);
        if ("FINISHED".equals(String.valueOf(current.get("status")))) {
            List<Long> reviewIds = jdbc.queryForList(
                    "select id from interview_review_record where mock_interview_session_id=?",
                    Long.class, sessionId);
            if (!reviewIds.isEmpty()) return review(reviewIds.get(0));
            throw BusinessException.of(CommonCode.PARAM_ERROR, "面试已结束但复盘记录尚未生成");
        }
        MockInterviewLifecycle.requireSessionTransition(String.valueOf(current.get("status")), "FINISHED");
        List<Map<String, Object>> dialogue = messages(sessionId);
        Number version = (Number) current.get("version");
        Long reviewId = transactions.execute(ignored -> {
            int updated = jdbc.update("""
                    update mock_interview_session set status='FINISHED',finished_at=now(),
                        version=version+1,updated_at=now()
                    where id=? and student_id=? and status='IN_PROGRESS' and version=?
                    """, sessionId, StudentContext.requireStudentId(), version.intValue());
            if (updated == 0) throw BusinessException.of(CommonCode.PARAM_ERROR, "面试状态已经变化，请刷新页面");
            Number id = new SimpleJdbcInsert(jdbc).withTableName("interview_review_record")
                    .usingGeneratedKeyColumns("id").executeAndReturnKey(new MapSqlParameterSource()
                            .addValue("student_id", StudentContext.requireStudentId())
                            .addValue("mock_interview_session_id", sessionId)
                            .addValue("source_type", "MOCK_INTERVIEW")
                            .addValue("interview_time", LocalDateTime.now())
                            .addValue("dialogue_json", JSON.toJSONString(dialogue))
                            .addValue("report_status", "PENDING")
                            .addValue("created_at", LocalDateTime.now())
                            .addValue("updated_at", LocalDateTime.now()));
            return id.longValue();
        });
        MockInterviewLifecycle.requireReviewTransition("PENDING", "PROCESSING");
        jdbc.update("""
                update interview_review_record set report_status='PROCESSING',updated_at=now()
                where id=? and report_status='PENDING'
                """, reviewId);
        try {
            JSONObject report = ai.generateReview(String.valueOf(current.get("resume_text_snapshot")), dialogue);
            MockInterviewLifecycle.requireReviewTransition("PROCESSING", "SUCCESS");
            jdbc.update("""
                    update interview_review_record set report_status='SUCCESS',report_json=?,
                        report_generated_at=now(),report_error_message=null,updated_at=now()
                    where id=? and report_status='PROCESSING'
                    """, report.toJSONString(), reviewId);
        } catch (RuntimeException error) {
            MockInterviewLifecycle.requireReviewTransition("PROCESSING", "FAILED");
            jdbc.update("""
                    update interview_review_record set report_status='FAILED',report_error_message=?,updated_at=now()
                    where id=? and report_status='PROCESSING'
                    """, safeError(error, "复盘报告生成失败"), reviewId);
        }
        return review(reviewId);
    }

    public List<Map<String, Object>> sessions() {
        Long studentId = StudentContext.requireStudentId();
        return jdbc.queryForList("""
                select id,resume_file_name,profile_status,status,started_at,finished_at,created_at
                from mock_interview_session where student_id=? order by id desc
                """, studentId);
    }

    public Map<String, Object> session(Long sessionId) {
        Map<String, Object> row = requiredSession(sessionId, false);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("resumeFileName", row.get("resume_file_name"));
        result.put("profileStatus", row.get("profile_status"));
        result.put("profileErrorMessage", row.get("profile_error_message"));
        result.put("profile", parseObject(row.get("profile_json")));
        result.put("status", row.get("status"));
        result.put("currentQuestion", row.get("current_question"));
        result.put("startedAt", row.get("started_at"));
        result.put("finishedAt", row.get("finished_at"));
        result.put("messages", messages(sessionId));
        return result;
    }

    public List<Map<String, Object>> reviews() {
        return jdbc.queryForList("""
                select id,mock_interview_session_id as mockInterviewSessionId,source_type as sourceType,
                       audio_file_name as audioFileName,transcript_status as transcriptStatus,
                       transcript_error_message as transcriptErrorMessage,
                       report_status as reportStatus,report_error_message as reportErrorMessage,
                       report_generated_at as reportGeneratedAt,created_at as createdAt
                from interview_review_record where student_id=? order by id desc
                """, StudentContext.requireStudentId());
    }

    public Map<String, Object> review(Long reviewId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select * from interview_review_record where id=? and student_id=?
                """, reviewId, StudentContext.requireStudentId());
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "面试复盘不存在");
        Map<String, Object> row = rows.get(0);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("mockInterviewSessionId", row.get("mock_interview_session_id"));
        result.put("sourceType", row.get("source_type"));
        result.put("audioFileName", row.get("audio_file_name"));
        result.put("audioFileSize", row.get("audio_file_size"));
        result.put("remark", row.get("remark"));
        result.put("transcriptStatus", row.get("transcript_status"));
        result.put("transcriptErrorMessage", row.get("transcript_error_message"));
        result.put("dialogue", parseList(row.get("dialogue_json")));
        result.put("reportStatus", row.get("report_status"));
        result.put("report", parseObject(row.get("report_json")));
        result.put("reportErrorMessage", row.get("report_error_message"));
        result.put("reportGeneratedAt", row.get("report_generated_at"));
        result.put("createdAt", row.get("created_at"));
        return result;
    }

    private Map<String, Object> requiredStudentWithResume(Long studentId) {
        List<Map<String, Object>> rows = jdbc.queryForList("select * from student where id=?", studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "学生不存在");
        Map<String, Object> row = rows.get(0);
        if (!"PARSE_SUCCESS".equals(String.valueOf(row.get("resume_parse_status")))
                || !StringUtils.hasText(String.valueOf(row.get("resume_text")))) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "请先上传并完成简历解析");
        }
        return row;
    }

    private Map<String, Object> requiredSession(Long sessionId, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select * from mock_interview_session where id=? and student_id=?
                """ + (lock ? " for update" : ""), sessionId, StudentContext.requireStudentId());
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "模拟面试会话不存在");
        return rows.get(0);
    }

    private void requireProfileSuccess(Map<String, Object> session) {
        if (!"PROFILE_SUCCESS".equals(String.valueOf(session.get("profile_status")))) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "候选人画像尚未生成成功");
        }
    }

    private Map<String, Object> profile(Map<String, Object> session) {
        Map<String, Object> value = parseObject(session.get("profile_json"));
        if (value == null) throw BusinessException.of(CommonCode.PARAM_ERROR, "候选人画像不存在");
        return value;
    }

    /** 从启用题库提供少量候选方向，最终问题仍由模型结合画像和历史生成。 */
    private List<Map<String, Object>> candidateQuestions(Map<String, Object> profile) {
        String profileText = JSON.toJSONString(profile).toLowerCase();
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select id,question,category,sub_category,difficulty,tags,appear_count
                from interview_question_bank where enabled=1 order by appear_count desc,id limit 50
                """);
        rows.sort((left, right) -> Integer.compare(questionScore(right, profileText), questionScore(left, profileText)));
        return rows.stream().limit(12).map(row -> {
            Map<String, Object> candidate = new LinkedHashMap<>();
            candidate.put("id", row.get("id"));
            candidate.put("question", row.get("question"));
            candidate.put("category", row.get("category"));
            candidate.put("difficulty", row.get("difficulty"));
            return candidate;
        }).toList();
    }

    private int questionScore(Map<String, Object> row, String profileText) {
        int score = 0;
        String searchable = String.join(",",
                String.valueOf(row.get("category")), String.valueOf(row.get("sub_category")),
                String.valueOf(row.get("tags"))).toLowerCase();
        for (String token : searchable.split("[,，/\\s]+")) {
            if (token.length() > 1 && profileText.contains(token)) score += 10;
        }
        Object count = row.get("appear_count");
        return score + (count instanceof Number number ? Math.min(5, number.intValue()) : 0);
    }

    private <T> T withSessionLock(Long sessionId, Supplier<T> action) {
        ReentrantLock lock = sessionLocks.computeIfAbsent(sessionId, ignored -> new ReentrantLock());
        if (!lock.tryLock()) throw BusinessException.of(CommonCode.PARAM_ERROR, "当前面试正在处理上一操作，请稍后重试");
        try {
            return action.get();
        } finally {
            lock.unlock();
            sessionLocks.remove(sessionId, lock);
        }
    }

    private void insertMessage(Long sessionId, String role, String requestId, String content) {
        jdbc.update("insert into mock_interview_message(session_id,role,request_id,content,created_at) values(?,?,?,?,now())",
                sessionId, role, requestId, content);
    }

    private List<Map<String, Object>> messages(Long sessionId) {
        return jdbc.queryForList("""
                select id,role,request_id as requestId,content,created_at as createdAt from mock_interview_message
                where session_id=? order by id
                """, sessionId);
    }

    private String parseResume(byte[] content, String extension) {
        try {
            if ("docx".equals(extension)) {
                try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content))) {
                    List<String> lines = new ArrayList<>();
                    document.getParagraphs().forEach(item -> lines.add(item.getText()));
                    document.getTables().forEach(table -> table.getRows().forEach(row ->
                            row.getTableCells().forEach(cell -> lines.add(cell.getText()))));
                    return String.join("\n", lines);
                }
            }
            throw BusinessException.of(CommonCode.PARAM_ERROR, "当前环境仅支持 DOCX 简历");
        } catch (IOException error) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "无法解析该简历文件");
        }
    }

    private String normalizeResumeText(String raw) {
        String text = raw.replace('\u00a0', ' ').replaceAll("[\\t\\x0B\\f\\r]+", " ")
                .replaceAll(" *\\n *", "\n").replaceAll("\\n{3,}", "\n\n").trim();
        if (!StringUtils.hasText(text)) throw BusinessException.of(CommonCode.PARAM_ERROR, "简历中没有可读取的文本");
        return text.length() > MAX_RESUME_CHARS ? text.substring(0, MAX_RESUME_CHARS) : text;
    }

    private Map<String, Object> camelResume(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("objectKey", row.get("resume_object_key"));
        result.put("fileName", row.get("resume_file_name"));
        result.put("fileSize", row.get("resume_file_size"));
        result.put("uploadedAt", row.get("resume_uploaded_at"));
        result.put("parseStatus", row.get("resume_parse_status"));
        result.put("parseErrorMessage", row.get("resume_parse_error_message"));
        result.put("parsedAt", row.get("resume_parsed_at"));
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseObject(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return null;
        return JSON.parseObject(String.valueOf(value), Map.class);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseList(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return List.of();
        List<Map<String, Object>> result = new ArrayList<>();
        result.addAll(JSON.parseArray(String.valueOf(value), JSONObject.class));
        return result;
    }

    private String safeError(Throwable error, String fallback) {
        String message = error.getMessage();
        if (!StringUtils.hasText(message)) return fallback;
        return message.length() > 450 ? message.substring(0, 450) : message;
    }
}
