package com.lzh.models.exam.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.exam.pojo.ExamModels;
import com.lzh.models.exam.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 管理端考试题库、组卷、考试安排和阅卷 RESTful 接口。 */
@RestController
@RequestMapping("/api")
public class ExamController {
    private final ExamService service;
    public ExamController(ExamService service) { this.service = service; }

    /** 加载课程、阶段、班级与监考人员选项。 */
    @GetMapping("/exam-options") @RequirePermission(PermissionCodes.EXAM_READ)
    public ApiResponse<Map<String, Object>> options(@RequestParam(required = false) Long courseId) { return ApiResponse.success(service.options(courseId)); }

    @GetMapping("/examQuestions") @RequirePermission(PermissionCodes.EXAM_QUESTION_READ)
    public ApiResponse<List<Map<String, Object>>> questions(@RequestParam(required=false) String type,
            @RequestParam(required=false) Long courseId, @RequestParam(required=false) String stageName,
            @RequestParam(required=false) String difficulty,
            @RequestParam(required=false) String status, @RequestParam(required=false) String keyword) {
        return ApiResponse.success(service.questions(type, courseId, stageName, difficulty, status, keyword));
    }
    @GetMapping("/examQuestions/{id}") @RequirePermission(PermissionCodes.EXAM_QUESTION_READ)
    public ApiResponse<Map<String,Object>> question(@PathVariable Long id) { return ApiResponse.success(service.question(id)); }
    @PostMapping("/examQuestions") @RequirePermission(PermissionCodes.EXAM_QUESTION_WRITE)
    public ApiResponse<Long> createQuestion(@Valid @RequestBody ExamModels.QuestionSaveReq req) { return ApiResponse.success(service.createQuestion(req)); }
    @PutMapping("/examQuestions/{id}") @RequirePermission(PermissionCodes.EXAM_QUESTION_WRITE)
    public ApiResponse<Void> updateQuestion(@PathVariable Long id,@Valid @RequestBody ExamModels.QuestionSaveReq req) { service.updateQuestion(id,req); return ApiResponse.success(); }
    @PutMapping("/examQuestions/{id}/status") @RequirePermission(PermissionCodes.EXAM_QUESTION_WRITE)
    public ApiResponse<Void> questionStatus(@PathVariable Long id,@Valid @RequestBody ExamModels.StatusReq req) { service.updateQuestionStatus(id,req.getStatus()); return ApiResponse.success(); }
    @DeleteMapping("/examQuestions/{id}") @RequirePermission(PermissionCodes.EXAM_QUESTION_DELETE)
    public ApiResponse<Void> deleteQuestion(@PathVariable Long id) { service.deleteQuestion(id); return ApiResponse.success(); }

    @GetMapping("/examPapers") @RequirePermission(PermissionCodes.EXAM_PAPER_READ)
    public ApiResponse<List<Map<String,Object>>> papers(@RequestParam(required=false) Long courseId,@RequestParam(required=false) String keyword) { return ApiResponse.success(service.papers(courseId,keyword)); }
    @GetMapping("/examPapers/{id}") @RequirePermission(PermissionCodes.EXAM_PAPER_READ)
    public ApiResponse<Map<String,Object>> paper(@PathVariable Long id) { return ApiResponse.success(service.paper(id)); }
    @PostMapping("/examPapers") @RequirePermission(PermissionCodes.EXAM_PAPER_WRITE)
    public ApiResponse<Long> createPaper(@Valid @RequestBody ExamModels.PaperSaveReq req) { return ApiResponse.success(service.createPaper(req)); }
    @PutMapping("/examPapers/{id}") @RequirePermission(PermissionCodes.EXAM_PAPER_WRITE)
    public ApiResponse<Void> updatePaper(@PathVariable Long id,@Valid @RequestBody ExamModels.PaperSaveReq req) { service.updatePaper(id,req); return ApiResponse.success(); }
    @DeleteMapping("/examPapers/{id}") @RequirePermission(PermissionCodes.EXAM_PAPER_DELETE)
    public ApiResponse<Void> deletePaper(@PathVariable Long id) { service.deletePaper(id); return ApiResponse.success(); }

    @GetMapping("/exams") @RequirePermission(PermissionCodes.EXAM_SCHEDULE_READ)
    public ApiResponse<List<Map<String,Object>>> exams(@RequestParam(required=false) Long classId,@RequestParam(required=false) String keyword) { return ApiResponse.success(service.exams(classId,keyword)); }
    @GetMapping("/exams/{id}") @RequirePermission(PermissionCodes.EXAM_SCHEDULE_READ)
    public ApiResponse<Map<String,Object>> exam(@PathVariable Long id) { return ApiResponse.success(service.exam(id)); }
    @PostMapping("/exams") @RequirePermission(PermissionCodes.EXAM_SCHEDULE_WRITE)
    public ApiResponse<Long> createExam(@Valid @RequestBody ExamModels.ExamSaveReq req) { return ApiResponse.success(service.createExam(req)); }
    @PutMapping("/exams/{id}") @RequirePermission(PermissionCodes.EXAM_SCHEDULE_WRITE)
    public ApiResponse<Void> updateExam(@PathVariable Long id,@Valid @RequestBody ExamModels.ExamSaveReq req) { service.updateExam(id,req); return ApiResponse.success(); }
    @PutMapping("/exams/{id}/answer-visible") @RequirePermission(PermissionCodes.EXAM_SCHEDULE_WRITE)
    public ApiResponse<Void> answerVisible(@PathVariable Long id,@Valid @RequestBody ExamModels.VisibilityReq req) { service.updateAnswerVisible(id,req.getAnswerVisible()); return ApiResponse.success(); }
    @DeleteMapping("/exams/{id}") @RequirePermission(PermissionCodes.EXAM_SCHEDULE_DELETE)
    public ApiResponse<Void> deleteExam(@PathVariable Long id) { service.deleteExam(id); return ApiResponse.success(); }

    @GetMapping("/exams/{id}/submissions") @RequirePermission(PermissionCodes.EXAM_GRADE)
    public ApiResponse<List<Map<String,Object>>> submissions(@PathVariable Long id) { return ApiResponse.success(service.submissions(id)); }
    @GetMapping("/exams/submissions/{recordId}") @RequirePermission(PermissionCodes.EXAM_GRADE)
    public ApiResponse<Map<String,Object>> submission(@PathVariable Long recordId) { return ApiResponse.success(service.submission(recordId)); }
    @PutMapping("/exams/submissions/{recordId}/grade") @RequirePermission(PermissionCodes.EXAM_GRADE)
    public ApiResponse<Void> grade(@PathVariable Long recordId,@Valid @RequestBody ExamModels.GradeReq req) { service.grade(recordId,req); return ApiResponse.success(); }
}
