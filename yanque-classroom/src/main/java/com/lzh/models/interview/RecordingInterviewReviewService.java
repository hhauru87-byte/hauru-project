package com.lzh.models.interview;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.HomeworkFileTypes;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.models.student.StudentContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 真实面试录音复盘：创建档案、提交 ASR、轮询、对话整理和报告生成。 */
@Service
@Slf4j
public class RecordingInterviewReviewService {
    private static final long MAX_AUDIO_BYTES = 512L * 1024 * 1024;
    private static final Set<String> AUDIO_EXTENSIONS = Set.of("mp3", "wav", "ogg", "m4a", "aac", "mp4");

    private final JdbcTemplate jdbc;
    private final TosPreSignedUrlService tos;
    private final RecordingAsrClient asr;
    private final RecordingAsrProperties properties;
    private final MockInterviewPythonClient ai;

    public RecordingInterviewReviewService(JdbcTemplate jdbc, TosPreSignedUrlService tos,
            RecordingAsrClient asr, RecordingAsrProperties properties, MockInterviewPythonClient ai) {
        this.jdbc = jdbc;
        this.tos = tos;
        this.asr = asr;
        this.properties = properties;
        this.ai = ai;
    }

    public Map<String, Object> create(MockInterviewModels.CreateRecordingReviewReq req) {
        Long studentId = StudentContext.requireStudentId();
        String prefix = TosPreSignedUrlService.STUDENT_INTERVIEW_RECORDING_PREFIX + studentId + "/";
        if (!req.getObjectKey().startsWith(prefix)) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID, "录音必须位于当前学生专属目录");
        }
        String extension = HomeworkFileTypes.requireExtension(req.getFileName());
        if (!AUDIO_EXTENSIONS.contains(extension)) {
            throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID, "仅支持 MP3、WAV、OGG、M4A、AAC、MP4 录音");
        }
        if (req.getFileSize() > MAX_AUDIO_BYTES) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "录音文件不能超过512MB");
        }
        Number id = new SimpleJdbcInsert(jdbc).withTableName("interview_review_record")
                .usingGeneratedKeyColumns("id").executeAndReturnKey(new MapSqlParameterSource()
                        .addValue("student_id", studentId)
                        .addValue("source_type", "RECORDING")
                        .addValue("audio_object_key", req.getObjectKey().trim())
                        .addValue("audio_file_name", req.getFileName().trim())
                        .addValue("audio_file_size", req.getFileSize())
                        .addValue("remark", trimToNull(req.getRemark()))
                        .addValue("transcript_status", "PENDING")
                        .addValue("report_status", "PENDING")
                        .addValue("created_at", LocalDateTime.now())
                        .addValue("updated_at", LocalDateTime.now()));
        return detail(id.longValue(), studentId);
    }

    /** PENDING/FAILED -> PROCESSING；远程提交失败时按状态机回到 FAILED。 */
    public Map<String, Object> startTranscription(Long reviewId) {
        Long studentId = StudentContext.requireStudentId();
        return startTranscription(reviewId, studentId);
    }

    /** 管理端完成数据范围校验后可代表该学生重试转写。 */
    public Map<String, Object> startTranscription(Long reviewId, Long studentId) {
        Map<String, Object> row = required(reviewId, studentId);
        String current = String.valueOf(row.get("transcript_status"));
        MockInterviewLifecycle.requireTranscriptTransition(current, "PROCESSING");
        if (!asr.configured()) throw BusinessException.of(CommonCode.PARAM_ERROR, "豆包录音识别尚未配置");
        String taskId = UUID.randomUUID().toString();
        String audioUrl = tos.createDownloadUrl(String.valueOf(row.get("audio_object_key"))).getDownloadUrl();
        int updated = jdbc.update("""
                update interview_review_record set transcript_status='PROCESSING',transcript_task_id=?,
                    transcript_error_message=null,transcript_started_at=now(),transcript_completed_at=null,updated_at=now()
                where id=? and student_id=? and transcript_status=?
                """, taskId, reviewId, studentId, current);
        if (updated == 0) throw BusinessException.of(CommonCode.PARAM_ERROR, "转写状态已经变化，请刷新页面");
        try {
            asr.submit(taskId, audioUrl);
        } catch (RuntimeException error) {
            failTranscript(reviewId, "PROCESSING", safeError(error, "录音转写提交失败"));
            throw BusinessException.of(CommonCode.PARAM_ERROR, "录音转写提交失败，请稍后重试");
        }
        return detail(reviewId, studentId);
    }

    public Map<String, Object> retryReport(Long reviewId) {
        Long studentId = StudentContext.requireStudentId();
        Map<String, Object> row = required(reviewId, studentId);
        if (!"SUCCESS".equals(String.valueOf(row.get("transcript_status")))) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "录音转写完成后才能生成复盘报告");
        }
        String current = String.valueOf(row.get("report_status"));
        MockInterviewLifecycle.requireReviewTransition(current, "PROCESSING");
        if (jdbc.update("update interview_review_record set report_status='PROCESSING',report_error_message=null,updated_at=now() where id=? and student_id=? and report_status=?",
                reviewId, studentId, current) == 0) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "报告状态已经变化，请刷新页面");
        }
        generateReport(reviewId);
        return detail(reviewId, studentId);
    }

    @Scheduled(fixedDelayString = "${interview.recording-asr.poll-delay-millis:5000}", initialDelay = 10000L)
    public void pollProcessingTasks() {
        recoverInterruptedLocalStages();
        if (!asr.configured()) return;
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select id,transcript_task_id,transcript_started_at from interview_review_record
                where source_type='RECORDING' and transcript_status='PROCESSING'
                order by id limit 10
                """);
        for (Map<String, Object> row : rows) {
            long id = ((Number) row.get("id")).longValue();
            try {
                if (timedOut(row.get("transcript_started_at"))) {
                    failTranscript(id, "PROCESSING", "录音转写超过等待时间");
                    continue;
                }
                RecordingAsrClient.AsrResponse response = asr.query(String.valueOf(row.get("transcript_task_id")));
                if (response.pending()) continue;
                if (!response.success()) {
                    failTranscript(id, "PROCESSING", "豆包录音识别失败：" + response.safeMessage());
                    continue;
                }
                completeAsr(id, response.body());
            } catch (RuntimeException error) {
                // 网络抖动由下一轮继续查询，只有明确业务失败或整体超时才进入 FAILED。
                log.warn("查询录音转写任务失败，将在下一轮重试，reviewId={}", id, error);
            }
        }
    }

    /**
     * 恢复服务重启时遗留的本地处理阶段。
     *
     * <p>ASR 已完成但尚未调用大模型的记录可以安全地重新消费；已经进入大模型调用的记录
     * 无法判断远端是否执行完成，因此超时后按状态机转为失败，交给用户显式重试。</p>
     */
    private void recoverInterruptedLocalStages() {
        List<Map<String, Object>> pendingRows = jdbc.queryForList("""
                select id,transcript_raw_json from interview_review_record
                where source_type='RECORDING' and transcript_status='POLISH_PENDING'
                order by id limit 10
                """);
        for (Map<String, Object> row : pendingRows) {
            long id = ((Number) row.get("id")).longValue();
            try {
                JSONObject raw = JSON.parseObject(String.valueOf(row.get("transcript_raw_json")));
                polishDialogue(id, utterances(raw));
            } catch (RuntimeException error) {
                failPolishStage(id, safeError(error, "结构化对话整理失败"));
            }
        }
        jdbc.queryForList("""
                select id from interview_review_record
                where source_type='RECORDING' and transcript_status='POLISH_PROCESSING'
                  and updated_at < date_sub(now(), interval 10 minute)
                """).forEach(row -> failTranscript(((Number) row.get("id")).longValue(),
                "POLISH_PROCESSING", "结构化对话整理超时，请重试"));
        MockInterviewLifecycle.requireReviewTransition("PROCESSING", "FAILED");
        jdbc.update("""
                update interview_review_record set report_status='FAILED',
                    report_error_message='复盘报告生成中断，请重试',updated_at=now()
                where source_type='RECORDING' and report_status='PROCESSING'
                  and updated_at < date_sub(now(), interval 10 minute)
                """);
    }

    private void failPolishStage(long id, String message) {
        List<String> statuses = jdbc.queryForList(
                "select transcript_status from interview_review_record where id=?", String.class, id);
        if (statuses.isEmpty()) return;
        String current = statuses.get(0);
        if ("POLISH_PENDING".equals(current)) {
            try {
                transitionTranscript(id, "POLISH_PENDING", "POLISH_PROCESSING", null);
                current = "POLISH_PROCESSING";
            } catch (IllegalStateException ignored) {
                return;
            }
        }
        if ("POLISH_PROCESSING".equals(current)) failTranscript(id, current, message);
    }

    private void completeAsr(long id, JSONObject raw) {
        List<Map<String, Object>> utterances = utterances(raw);
        if (utterances.isEmpty()) {
            failTranscript(id, "PROCESSING", "录音中没有识别到有效语音");
            return;
        }
        transitionTranscript(id, "PROCESSING", "POLISH_PENDING", """
                transcript_raw_json=?,transcript_completed_at=now(),transcript_error_message=null
                """, raw.toJSONString());
        polishDialogue(id, utterances);
    }

    private void polishDialogue(long id, List<Map<String, Object>> utterances) {
        if (utterances.isEmpty()) {
            transitionTranscript(id, "POLISH_PENDING", "POLISH_PROCESSING", null);
            failTranscript(id, "POLISH_PROCESSING", "录音中没有识别到有效语音");
            return;
        }
        transitionTranscript(id, "POLISH_PENDING", "POLISH_PROCESSING", null);
        try {
            List<Map<String, Object>> dialogue = ai.polishDialogue(utterances);
            transitionTranscript(id, "POLISH_PROCESSING", "SUCCESS", "dialogue_json=?", JSON.toJSONString(dialogue));
            startInitialReport(id);
        } catch (RuntimeException error) {
            failTranscript(id, "POLISH_PROCESSING", safeError(error, "结构化对话整理失败"));
        }
    }

    private void startInitialReport(long id) {
        MockInterviewLifecycle.requireReviewTransition("PENDING", "PROCESSING");
        if (jdbc.update("update interview_review_record set report_status='PROCESSING',updated_at=now() where id=? and report_status='PENDING'", id) == 1) {
            generateReport(id);
        }
    }

    private void generateReport(long id) {
        Map<String, Object> row = jdbc.queryForMap("""
                select r.dialogue_json,coalesce(nullif(s.resume_text,''),'学生未提供简历，本次仅依据真实面试对话复盘。') resume_text
                from interview_review_record r join student s on s.id=r.student_id where r.id=?
                """, id);
        try {
            List<Map<String, Object>> dialogue = parseList(row.get("dialogue_json"));
            JSONObject report = ai.generateReview(String.valueOf(row.get("resume_text")), dialogue);
            MockInterviewLifecycle.requireReviewTransition("PROCESSING", "SUCCESS");
            jdbc.update("""
                    update interview_review_record set report_status='SUCCESS',report_json=?,report_generated_at=now(),
                        report_error_message=null,updated_at=now() where id=? and report_status='PROCESSING'
                    """, report.toJSONString(), id);
        } catch (RuntimeException error) {
            MockInterviewLifecycle.requireReviewTransition("PROCESSING", "FAILED");
            jdbc.update("update interview_review_record set report_status='FAILED',report_error_message=?,updated_at=now() where id=? and report_status='PROCESSING'",
                    safeError(error, "复盘报告生成失败"), id);
        }
    }

    private void transitionTranscript(long id, String current, String next, String extraSet, Object... extraParams) {
        MockInterviewLifecycle.requireTranscriptTransition(current, next);
        String sql = "update interview_review_record set transcript_status=?,updated_at=now()"
                + (StringUtils.hasText(extraSet) ? "," + extraSet : "") + " where id=? and transcript_status=?";
        List<Object> params = new ArrayList<>();
        params.add(next);
        params.addAll(List.of(extraParams));
        params.add(id);
        params.add(current);
        if (jdbc.update(sql, params.toArray()) == 0) throw new IllegalStateException("录音转写状态已经变化");
    }

    private void failTranscript(long id, String current, String message) {
        try {
            MockInterviewLifecycle.requireTranscriptTransition(current, "FAILED");
            jdbc.update("update interview_review_record set transcript_status='FAILED',transcript_error_message=?,updated_at=now() where id=? and transcript_status=?",
                    message, id, current);
        } catch (IllegalStateException ignored) {
            // 另一实例已经推进状态时，本次轮询不覆盖新状态。
        }
    }

    private List<Map<String, Object>> utterances(JSONObject raw) {
        JSONObject result = raw.getJSONObject("result");
        if (result == null) return List.of();
        JSONArray values = result.getJSONArray("utterances");
        List<Map<String, Object>> output = new ArrayList<>();
        if (values != null) {
            for (Object value : values) {
                JSONObject item = (JSONObject) value;
                if (!StringUtils.hasText(item.getString("text"))) continue;
                Map<String, Object> normalized = new LinkedHashMap<>();
                JSONObject additions = item.getJSONObject("additions");
                Object speaker = item.getOrDefault("speaker_id", item.getOrDefault("speaker", null));
                if (speaker == null && additions != null) speaker = additions.getOrDefault("speaker_id", additions.getOrDefault("speaker", "UNKNOWN"));
                normalized.put("speaker", speaker == null ? "UNKNOWN" : speaker);
                normalized.put("startTime", item.get("start_time"));
                normalized.put("endTime", item.get("end_time"));
                normalized.put("text", item.getString("text").trim());
                output.add(normalized);
            }
        }
        if (output.isEmpty() && StringUtils.hasText(result.getString("text"))) {
            output.add(Map.of("speaker", "UNKNOWN", "text", result.getString("text").trim()));
        }
        return output;
    }

    public Map<String, Object> detail(Long id, Long studentId) {
        Map<String, Object> row = required(id, studentId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("sourceType", row.get("source_type"));
        result.put("audioFileName", row.get("audio_file_name"));
        result.put("audioFileSize", row.get("audio_file_size"));
        result.put("remark", row.get("remark"));
        result.put("transcriptStatus", row.get("transcript_status"));
        result.put("transcriptErrorMessage", row.get("transcript_error_message"));
        result.put("dialogue", parseList(row.get("dialogue_json")));
        result.put("reportStatus", row.get("report_status"));
        result.put("reportErrorMessage", row.get("report_error_message"));
        result.put("report", parseObject(row.get("report_json")));
        result.put("createdAt", row.get("created_at"));
        return result;
    }

    private Map<String, Object> required(Long id, Long studentId) {
        List<Map<String, Object>> rows = jdbc.queryForList("select * from interview_review_record where id=? and student_id=? and source_type='RECORDING'", id, studentId);
        if (rows.isEmpty()) throw BusinessException.of(CommonCode.NOT_FOUND, "录音面试复盘不存在");
        return rows.get(0);
    }

    private boolean timedOut(Object value) {
        if (!(value instanceof LocalDateTime started)) return false;
        return started.plusMinutes(Math.max(5L, properties.getTimeoutMinutes())).isBefore(LocalDateTime.now());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseObject(Object value) {
        return value == null ? null : JSON.parseObject(String.valueOf(value), Map.class);
    }

    private List<Map<String, Object>> parseList(Object value) {
        if (value == null) return List.of();
        List<Map<String, Object>> output = new ArrayList<>();
        output.addAll(JSON.parseArray(String.valueOf(value), JSONObject.class));
        return output;
    }

    private String safeError(Throwable error, String fallback) {
        String value = error == null ? null : error.getMessage();
        String message = StringUtils.hasText(value) ? value : fallback;
        return message.substring(0, Math.min(450, message.length()));
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
