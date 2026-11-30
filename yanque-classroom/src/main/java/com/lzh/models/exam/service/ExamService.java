package com.lzh.models.exam.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.exam.mapper.ExamMapper;
import com.lzh.models.exam.pojo.ExamModels;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 管理端考试业务。
 *
 * <p>服务层负责题型规则、课程阶段归属、试卷总分、班级考试时间冲突和阅卷边界，
 * 前端的禁用状态仅用于提示，不能代替这里的最终校验。</p>
 */
@Service
public class ExamService {

    private static final Set<String> QUESTION_TYPES = Set.of("SINGLE", "MULTIPLE", "JUDGE", "FILL", "SHORT", "PROGRAMMING");
    private static final Set<String> DIFFICULTIES = Set.of("VERY_EASY", "EASY", "NORMAL", "HARD", "VERY_HARD");
    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");
    private static final Set<String> OBJECTIVE_TYPES = Set.of("SINGLE", "MULTIPLE", "JUDGE");

    private final ExamMapper mapper;

    public ExamService(ExamMapper mapper) {
        this.mapper = mapper;
    }

    /** 返回新增题目、试卷和场次所需的关联选项。 */
    public Map<String, Object> options(Long courseId) {
        Map<String, Object> result = new HashMap<>();
        result.put("courses", mapper.selectCourses());
        result.put("classes", mapper.selectClasses());
        result.put("invigilators", mapper.selectInvigilators());
        result.put("stages", courseId == null ? List.of() : mapper.selectCourseStages(courseId));
        return result;
    }

    public List<Map<String, Object>> questions(String type, Long courseId, String stageName,
                                                String difficulty, String status, String keyword) {
        return mapper.selectQuestions(normalizeEnum(type), courseId, normalize(stageName),
                normalizeEnum(difficulty), normalizeEnum(status), normalize(keyword));
    }

    public Map<String, Object> question(Long id) {
        Map<String, Object> item = requiredQuestion(id);
        item.put("options", mapper.selectQuestionOptions(id));
        item.put("courseStages", mapper.selectQuestionCourses(id));
        return item;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createQuestion(ExamModels.QuestionSaveReq req) {
        Map<String, Object> data = validateQuestion(req);
        mapper.insertQuestion(data);
        Long id = ((Number) data.get("id")).longValue();
        saveQuestionRelations(id, req);
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateQuestion(Long id, ExamModels.QuestionSaveReq req) {
        requiredQuestion(id);
        if (mapper.countQuestionPaperUses(id) > 0) {
            throw invalid("题目已被试卷引用，只能停用，不能修改题干或答案");
        }
        mapper.updateQuestion(id, validateQuestion(req));
        mapper.deleteQuestionOptions(id);
        mapper.deleteQuestionCourses(id);
        saveQuestionRelations(id, req);
    }

    public void updateQuestionStatus(Long id, String status) {
        requiredQuestion(id);
        String normalized = upper(status);
        if (!STATUSES.contains(normalized)) throw invalid("题目状态只能是 ENABLED 或 DISABLED");
        mapper.updateQuestionStatus(id, normalized);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(Long id) {
        requiredQuestion(id);
        if (mapper.countQuestionPaperUses(id) > 0) throw invalid("题目已被试卷引用，不能删除");
        mapper.deleteQuestionOptions(id);
        mapper.deleteQuestionCourses(id);
        mapper.deleteQuestion(id);
    }

    public List<Map<String, Object>> papers(Long courseId, String keyword) {
        return mapper.selectPapers(courseId, normalize(keyword));
    }

    public Map<String, Object> paper(Long id) {
        Map<String, Object> item = requiredPaper(id);
        item.put("questions", mapper.selectPaperQuestions(id));
        return item;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createPaper(ExamModels.PaperSaveReq req) {
        Map<String, Object> data = validatePaper(req);
        mapper.insertPaper(data);
        Long id = ((Number) data.get("id")).longValue();
        savePaperQuestions(id, req);
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePaper(Long id, ExamModels.PaperSaveReq req) {
        requiredPaper(id);
        if (mapper.countPaperExamUses(id) > 0) throw invalid("试卷已用于考试安排，不能修改");
        mapper.updatePaper(id, validatePaper(req));
        mapper.deletePaperQuestions(id);
        savePaperQuestions(id, req);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deletePaper(Long id) {
        requiredPaper(id);
        if (mapper.countPaperExamUses(id) > 0) throw invalid("试卷已用于考试安排，不能删除");
        mapper.deletePaperQuestions(id);
        mapper.deletePaper(id);
    }

    public List<Map<String, Object>> exams(Long classId, String keyword) {
        return mapper.selectExams(classId, normalize(keyword));
    }

    public Map<String, Object> exam(Long id) {
        return requiredExam(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createExam(ExamModels.ExamSaveReq req) {
        Map<String, Object> data = validateExam(req, null);
        mapper.insertExam(data);
        return ((Number) data.get("id")).longValue();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateExam(Long id, ExamModels.ExamSaveReq req) {
        requiredExam(id);
        if (mapper.countExamRecords(id) > 0) throw invalid("已有学生进入考试，不能修改考试安排");
        mapper.updateExam(id, validateExam(req, id));
    }

    public void updateAnswerVisible(Long id, Boolean answerVisible) {
        requiredExam(id);
        mapper.updateAnswerVisible(id, answerVisible);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteExam(Long id) {
        requiredExam(id);
        if (mapper.countExamRecords(id) > 0) throw invalid("已有学生考试记录，不能删除考试安排");
        mapper.deleteExam(id);
    }

    public List<Map<String, Object>> submissions(Long examId) {
        requiredExam(examId);
        return mapper.selectSubmissions(examId);
    }

    public Map<String, Object> submission(Long recordId) {
        Map<String, Object> item = mapper.selectSubmission(recordId);
        if (item == null) throw invalid("考试提交记录不存在");
        item.put("answers", mapper.selectSubmissionAnswers(recordId));
        return item;
    }

    /** 只允许给主观题评分；客观题分数由学生交卷流程自动计算。 */
    @Transactional(rollbackFor = Exception.class)
    public void grade(Long recordId, ExamModels.GradeReq req) {
        Map<String, Object> record = mapper.selectSubmission(recordId);
        if (record == null) throw invalid("考试提交记录不存在");
        if (!"SUBMITTED".equals(String.valueOf(record.get("status")))) throw invalid("只有已交卷记录才能批改");
        Set<Long> seen = new HashSet<>();
        for (ExamModels.GradeAnswerReq scoreReq : req.getAnswers()) {
            if (!seen.add(scoreReq.getAnswerId())) throw invalid("同一答题记录不能重复评分");
            Map<String, Object> answer = mapper.selectAnswerForGrade(scoreReq.getAnswerId());
            if (answer == null || ((Number) answer.get("recordId")).longValue() != recordId) throw invalid("答题记录不属于本次提交");
            if (OBJECTIVE_TYPES.contains(String.valueOf(answer.get("questionType")))) throw invalid("客观题由系统自动判分，不能手动修改");
            BigDecimal max = new BigDecimal(String.valueOf(answer.get("questionScore")));
            requireWholeScore(scoreReq.getScore(), "人工评分必须是整数，例如 0.0、5.0");
            if (scoreReq.getScore().compareTo(max) > 0) throw invalid("主观题得分不能超过题目分值");
            mapper.updateAnswerScore(scoreReq.getAnswerId(), scoreReq.getScore());
        }
        mapper.finishGrading(recordId);
    }

    private Map<String, Object> validateQuestion(ExamModels.QuestionSaveReq req) {
        String type = upper(req.getQuestionType());
        String difficulty = upper(req.getDifficulty());
        String status = upper(req.getStatus());
        if (!QUESTION_TYPES.contains(type)) throw invalid("不支持的题型");
        if (!DIFFICULTIES.contains(difficulty)) throw invalid("不支持的题目难度");
        if (!STATUSES.contains(status)) throw invalid("不支持的题目状态");

        List<ExamModels.QuestionOptionReq> options = req.getOptions() == null ? List.of() : req.getOptions();
        String answer = req.getAnswerContent().trim();
        if (type.equals("SINGLE") || type.equals("MULTIPLE")) {
            if (options.size() < 2) throw invalid("单选题和多选题至少需要两个选项");
            Set<String> keys = new HashSet<>();
            for (ExamModels.QuestionOptionReq option : options) {
                String key = upper(option.getOptionKey());
                if (!keys.add(key)) throw invalid("选项标识不能重复");
            }
            List<String> answers = canonicalAnswers(answer);
            if (type.equals("SINGLE") && answers.size() != 1) throw invalid("单选题只能设置一个正确答案");
            if (type.equals("MULTIPLE") && answers.size() < 2) throw invalid("多选题至少设置两个正确答案");
            if (!keys.containsAll(answers)) throw invalid("正确答案必须存在于选项中");
            answer = String.join(",", answers);
        } else if (!options.isEmpty()) {
            throw invalid("非选择题不能配置选项");
        } else if (type.equals("JUDGE")) {
            answer = upper(answer);
            if (!Set.of("TRUE", "FALSE").contains(answer)) throw invalid("判断题答案只能是 TRUE 或 FALSE");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("questionType", type);
        data.put("questionContent", req.getQuestionContent().trim());
        data.put("answerContent", answer);
        data.put("analysisContent", normalize(req.getAnalysisContent()));
        data.put("difficulty", difficulty);
        data.put("status", status);
        return data;
    }

    private void saveQuestionRelations(Long id, ExamModels.QuestionSaveReq req) {
        List<ExamModels.QuestionOptionReq> options = req.getOptions() == null ? List.of() : req.getOptions();
        for (int i = 0; i < options.size(); i++) {
            ExamModels.QuestionOptionReq option = options.get(i);
            mapper.insertQuestionOption(id, upper(option.getOptionKey()), option.getOptionContent().trim(),
                    option.getSortOrder() == null ? i + 1 : option.getSortOrder());
        }
        Set<Long> courseIds = new HashSet<>();
        for (ExamModels.QuestionCourseReq relation : req.getCourseStages() == null ? List.<ExamModels.QuestionCourseReq>of() : req.getCourseStages()) {
            if (!courseIds.add(relation.getCourseId())) throw invalid("同一道题在同一课程中只能关联一个阶段");
            if (!mapper.selectCourseStages(relation.getCourseId()).contains(relation.getStageName().trim())) {
                throw invalid("课程阶段不存在：" + relation.getStageName());
            }
            mapper.insertQuestionCourse(id, relation.getCourseId(), relation.getStageName().trim());
        }
    }

    private Map<String, Object> validatePaper(ExamModels.PaperSaveReq req) {
        requireWholeScore(req.getTotalScore(), "试卷总分和每道题分值必须是整数，例如 5.0、10.0");
        if (mapper.selectCourseStages(req.getCourseId()).isEmpty() && mapper.selectCourses().stream().noneMatch(c -> ((Number)c.get("id")).longValue() == req.getCourseId())) {
            throw invalid("课程不存在");
        }
        String stage = normalize(req.getStageName());
        if (stage != null && !mapper.selectCourseStages(req.getCourseId()).contains(stage)) throw invalid("试卷课程阶段不存在");
        Set<Long> ids = new HashSet<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (ExamModels.PaperQuestionReq item : req.getQuestions()) {
            requireWholeScore(item.getQuestionScore(), "试卷总分和每道题分值必须是整数，例如 5.0、10.0");
            if (!ids.add(item.getQuestionId())) throw invalid("试卷不能重复添加同一道题");
            Map<String, Object> question = requiredQuestion(item.getQuestionId());
            if (!"ENABLED".equals(String.valueOf(question.get("status")))) throw invalid("试卷只能使用已启用题目");
            boolean belongs = mapper.selectQuestionCourses(item.getQuestionId()).stream().anyMatch(link ->
                    ((Number) link.get("courseId")).longValue() == req.getCourseId()
                            && (stage == null || stage.equals(String.valueOf(link.get("stageName")))));
            if (!belongs) throw invalid("题目不属于当前试卷的课程或阶段");
            sum = sum.add(item.getQuestionScore());
        }
        if (sum.compareTo(req.getTotalScore()) != 0) throw invalid("各题分值之和必须等于试卷总分");
        Map<String, Object> data = new HashMap<>();
        data.put("paperName", req.getPaperName().trim()); data.put("courseId", req.getCourseId());
        data.put("stageName", stage); data.put("totalScore", req.getTotalScore());
        return data;
    }

    private void savePaperQuestions(Long paperId, ExamModels.PaperSaveReq req) {
        req.getQuestions().forEach(item -> mapper.insertPaperQuestion(paperId, item.getQuestionId(), item.getQuestionScore()));
    }

    private Map<String, Object> validateExam(ExamModels.ExamSaveReq req, Long excludeId) {
        Map<String, Object> paper = requiredPaper(req.getPaperId());
        Map<String, Object> clazz = mapper.selectClasses().stream().filter(c -> ((Number)c.get("id")).longValue() == req.getClassId()).findFirst()
                .orElseThrow(() -> invalid("班级不存在"));
        if (((Number) paper.get("courseId")).longValue() != ((Number) clazz.get("courseId")).longValue()) throw invalid("试卷课程与班级课程不一致");
        if (!req.getEndTime().isAfter(req.getStartTime())) throw invalid("考试结束时间必须晚于开考时间");
        long windowMinutes = java.time.Duration.between(req.getStartTime(), req.getEndTime()).toMinutes();
        if (req.getDurationMinutes() > windowMinutes) throw invalid("学生答题时长不能超过考试开放时间窗口");
        boolean invigilatorExists = mapper.selectInvigilators().stream().anyMatch(u -> ((Number)u.get("id")).longValue() == req.getInvigilatorUserId());
        if (!invigilatorExists) throw invalid("监考人不存在或已停用");
        if (mapper.countClassExamOverlap(req.getClassId(), req.getStartTime(), req.getEndTime(), excludeId) > 0) throw invalid("该班级在所选时间段已有考试");
        Map<String, Object> data = new HashMap<>();
        data.put("paperId", req.getPaperId()); data.put("classId", req.getClassId());
        data.put("startTime", req.getStartTime()); data.put("endTime", req.getEndTime());
        data.put("durationMinutes", req.getDurationMinutes()); data.put("invigilatorUserId", req.getInvigilatorUserId());
        return data;
    }

    private Map<String, Object> requiredQuestion(Long id) {
        Map<String, Object> item = mapper.selectQuestion(id);
        if (item == null) throw invalid("考试题目不存在");
        return new HashMap<>(item);
    }
    private Map<String, Object> requiredPaper(Long id) {
        Map<String, Object> item = mapper.selectPaper(id);
        if (item == null) throw invalid("试卷不存在");
        return new HashMap<>(item);
    }
    private Map<String, Object> requiredExam(Long id) {
        Map<String, Object> item = mapper.selectExam(id);
        if (item == null) throw invalid("考试安排不存在");
        return new HashMap<>(item);
    }
    private List<String> canonicalAnswers(String value) {
        List<String> result = new ArrayList<>();
        for (String part : value.replace('，', ',').split(",")) if (StringUtils.hasText(part)) result.add(upper(part));
        return result.stream().distinct().sorted().toList();
    }
    /** BigDecimal可以保留一位.0，但去掉末尾0后不能还有小数位。 */
    private void requireWholeScore(BigDecimal score, String message) {
        if (score == null || score.stripTrailingZeros().scale() > 0) throw invalid(message);
    }
    private String normalize(String value) { return StringUtils.hasText(value) ? value.trim() : null; }
    private String normalizeEnum(String value) { return StringUtils.hasText(value) ? upper(value) : null; }
    private String upper(String value) { return value == null ? null : value.trim().toUpperCase(Locale.ROOT); }
    private BusinessException invalid(String message) { return new BusinessException(CommonCode.PARAM_ERROR, message); }
}
