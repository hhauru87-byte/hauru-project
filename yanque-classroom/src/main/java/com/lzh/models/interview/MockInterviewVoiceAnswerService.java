package com.lzh.models.interview;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.HomeworkFileTypes;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.models.student.StudentContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 模拟面试的按轮语音回答适配器。
 *
 * <p>浏览器录制一轮 WAV 后直传 TOS，本服务异步调用豆包录音识别；得到最终文本后复用
 * 文字回答主流程生成下一问。它在流式 ASR/TTS 尚未完整配置时提供可实际使用的语音主路径。</p>
 */
@Service
@Slf4j
public class MockInterviewVoiceAnswerService {
    private static final long MAX_AUDIO_BYTES = 100L * 1024 * 1024;
    private static final Set<String> AUDIO_EXTENSIONS = Set.of("wav", "mp3", "ogg", "m4a", "aac", "mp4");

    private final JdbcTemplate jdbc;
    private final TosPreSignedUrlService tos;
    private final RecordingAsrClient asr;
    private final RecordingAsrProperties properties;
    private final MockInterviewService interviews;

    public MockInterviewVoiceAnswerService(JdbcTemplate jdbc, TosPreSignedUrlService tos,
            RecordingAsrClient asr, RecordingAsrProperties properties, MockInterviewService interviews) {
        this.jdbc = jdbc;
        this.tos = tos;
        this.asr = asr;
        this.properties = properties;
        this.interviews = interviews;
    }

    public Map<String, Object> submit(Long sessionId, MockInterviewModels.VoiceAnswerReq req) {
        Long studentId = StudentContext.requireStudentId();
        requireActiveSession(sessionId, studentId);
        String requestId = req.getRequestId().trim();
        List<Long> existing = jdbc.queryForList("""
                select id from mock_interview_voice_answer where session_id=? and request_id=?
                """, Long.class, sessionId, requestId);
        if (!existing.isEmpty()) return detail(existing.get(0), studentId);
        String prefix = TosPreSignedUrlService.STUDENT_INTERVIEW_ANSWER_PREFIX + studentId + "/";
        if (!req.getObjectKey().startsWith(prefix)) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID, "回答录音必须位于当前学生专属目录");
        }
        String extension = HomeworkFileTypes.requireExtension(req.getFileName());
        if (!AUDIO_EXTENSIONS.contains(extension)) {
            throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID, "语音回答仅支持 WAV、MP3、OGG、M4A、AAC、MP4");
        }
        if (req.getFileSize() > MAX_AUDIO_BYTES) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "单轮回答录音不能超过100MB");
        }
        if (!asr.configured()) throw BusinessException.of(CommonCode.PARAM_ERROR, "豆包语音识别尚未配置");
        Number id = new SimpleJdbcInsert(jdbc).withTableName("mock_interview_voice_answer")
                .usingGeneratedKeyColumns("id").executeAndReturnKey(new MapSqlParameterSource()
                        .addValue("session_id", sessionId)
                        .addValue("student_id", studentId)
                        .addValue("request_id", requestId)
                        .addValue("audio_object_key", req.getObjectKey().trim())
                        .addValue("audio_file_name", req.getFileName().trim())
                        .addValue("audio_file_size", req.getFileSize())
                        .addValue("status", "PENDING")
                        .addValue("created_at", LocalDateTime.now())
                        .addValue("updated_at", LocalDateTime.now()));
        start(id.longValue());
        return detail(id.longValue(), studentId);
    }

    public Map<String, Object> detail(Long id) {
        return detail(id, StudentContext.requireStudentId());
    }

    private void start(long id) {
        Map<String, Object> row = jdbc.queryForMap("select * from mock_interview_voice_answer where id=?", id);
        MockInterviewLifecycle.requireVoiceAnswerTransition(String.valueOf(row.get("status")), "PROCESSING");
        String taskId = UUID.randomUUID().toString();
        String audioUrl = tos.createDownloadUrl(String.valueOf(row.get("audio_object_key"))).getDownloadUrl();
        int updated = jdbc.update("""
                update mock_interview_voice_answer set status='PROCESSING',asr_task_id=?,error_message=null,updated_at=now()
                where id=? and status='PENDING'
                """, taskId, id);
        if (updated == 0) return;
        try {
            asr.submit(taskId, audioUrl);
        } catch (RuntimeException error) {
            fail(id, "PROCESSING", safeError(error, "语音识别提交失败"));
            throw BusinessException.of(CommonCode.PARAM_ERROR, "语音识别提交失败，请稍后重试");
        }
    }

    @Scheduled(fixedDelayString = "${interview.recording-asr.poll-delay-millis:5000}", initialDelay = 12000L)
    public void poll() {
        if (!asr.configured()) return;
        for (Map<String, Object> row : jdbc.queryForList("""
                select id from mock_interview_voice_answer where status='PENDING' order by id limit 10
                """)) {
            try {
                start(((Number) row.get("id")).longValue());
            } catch (RuntimeException error) {
                log.warn("恢复待提交的模拟面试语音回答失败，voiceAnswerId={}", row.get("id"), error);
            }
        }
        for (Map<String, Object> row : jdbc.queryForList("""
                select id,asr_task_id,created_at from mock_interview_voice_answer
                where status='PROCESSING' order by id limit 10
                """)) {
            long id = ((Number) row.get("id")).longValue();
            try {
                if (timedOut(row.get("created_at"))) {
                    fail(id, "PROCESSING", "语音识别超过等待时间，请重新录音");
                    continue;
                }
                RecordingAsrClient.AsrResponse response = asr.query(String.valueOf(row.get("asr_task_id")));
                if (response.pending()) continue;
                if (!response.success()) {
                    fail(id, "PROCESSING", "豆包语音识别失败：" + response.safeMessage());
                    continue;
                }
                String transcript = transcript(response.body());
                if (!StringUtils.hasText(transcript)) {
                    fail(id, "PROCESSING", "没有识别到有效回答，请重新录音");
                    continue;
                }
                transition(id, "PROCESSING", "TRANSCRIBED",
                        "transcript=?,asr_raw_json=?,error_message=null", transcript, response.body().toJSONString());
            } catch (RuntimeException error) {
                log.warn("查询模拟面试语音回答失败，将在下一轮重试，voiceAnswerId={}", id, error);
            }
        }
        jdbc.queryForList("select id from mock_interview_voice_answer where status='TRANSCRIBED' order by id limit 10")
                .forEach(row -> continueInterview(((Number) row.get("id")).longValue()));
        jdbc.queryForList("""
                select id from mock_interview_voice_answer where status='ANSWER_PROCESSING'
                and updated_at < date_sub(now(), interval 10 minute)
                """).forEach(row -> fail(((Number) row.get("id")).longValue(), "ANSWER_PROCESSING", "生成下一问超时，请重新提交"));
    }

    private void continueInterview(long id) {
        if (!transition(id, "TRANSCRIBED", "ANSWER_PROCESSING", null)) return;
        Map<String, Object> row = jdbc.queryForMap("select * from mock_interview_voice_answer where id=?", id);
        try {
            StudentContext.setStudentId(((Number) row.get("student_id")).longValue());
            MockInterviewModels.AnswerReq answer = new MockInterviewModels.AnswerReq();
            answer.setRequestId(String.valueOf(row.get("request_id")));
            answer.setContent(String.valueOf(row.get("transcript")));
            interviews.answer(((Number) row.get("session_id")).longValue(), answer);
            transition(id, "ANSWER_PROCESSING", "SUCCESS", null);
        } catch (RuntimeException error) {
            fail(id, "ANSWER_PROCESSING", safeError(error, "生成下一问失败"));
        } finally {
            StudentContext.clear();
        }
    }

    private String transcript(JSONObject raw) {
        JSONObject result = raw.getJSONObject("result");
        if (result == null) return null;
        if (StringUtils.hasText(result.getString("text"))) return result.getString("text").trim();
        JSONArray utterances = result.getJSONArray("utterances");
        if (utterances == null) return null;
        return utterances.stream().map(item -> ((JSONObject) item).getString("text"))
                .filter(StringUtils::hasText).map(String::trim).reduce((left, right) -> left + " " + right).orElse(null);
    }

    private boolean transition(long id, String current, String next, String extraSet, Object... extraParams) {
        MockInterviewLifecycle.requireVoiceAnswerTransition(current, next);
        String sql = "update mock_interview_voice_answer set status=?,updated_at=now()"
                + (StringUtils.hasText(extraSet) ? "," + extraSet : "") + " where id=? and status=?";
        java.util.ArrayList<Object> params = new java.util.ArrayList<>();
        params.add(next);
        params.addAll(List.of(extraParams));
        params.add(id);
        params.add(current);
        return jdbc.update(sql, params.toArray()) == 1;
    }

    private void fail(long id, String current, String message) {
        try {
            MockInterviewLifecycle.requireVoiceAnswerTransition(current, "FAILED");
            jdbc.update("""
                    update mock_interview_voice_answer set status='FAILED',error_message=?,updated_at=now()
                    where id=? and status=?
                    """, message, id, current);
        } catch (IllegalStateException ignored) {
            // 已被另一轮任务推进时不覆盖新状态。
        }
    }

    private Map<String, Object> detail(Long id, Long studentId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select id,session_id,request_id,status,transcript,error_message,created_at,updated_at
                from mock_interview_voice_answer where id=? and student_id=?
                """, id, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "语音回答不存在");
        Map<String, Object> row = rows.get(0);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("sessionId", row.get("session_id"));
        result.put("requestId", row.get("request_id"));
        result.put("status", row.get("status"));
        result.put("transcript", row.get("transcript"));
        result.put("errorMessage", row.get("error_message"));
        result.put("createdAt", row.get("created_at"));
        result.put("updatedAt", row.get("updated_at"));
        return result;
    }

    private void requireActiveSession(Long sessionId, Long studentId) {
        Integer count = jdbc.queryForObject("""
                select count(*) from mock_interview_session where id=? and student_id=? and status='IN_PROGRESS'
                """, Integer.class, sessionId, studentId);
        if (count == null || count == 0) throw BusinessException.of(CommonCode.PARAM_ERROR, "当前模拟面试不在进行中");
    }

    private String safeError(Throwable error, String fallback) {
        String value = error == null ? null : error.getMessage();
        String message = StringUtils.hasText(value) ? value : fallback;
        return message.substring(0, Math.min(450, message.length()));
    }

    private boolean timedOut(Object value) {
        if (!(value instanceof LocalDateTime started)) return false;
        return started.plusMinutes(Math.max(5L, properties.getTimeoutMinutes())).isBefore(LocalDateTime.now());
    }
}
