package com.lzh.models.student;

import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.upload.pojo.UploadPresignRes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

/** 学生端 REST 接口；支付与订单接口按当前迭代要求暂不接入。 */
@RestController
@RequestMapping("/student")
public class StudentPortalController {

    private final StudentPortalService service;

    public StudentPortalController(StudentPortalService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody StudentPortalModels.LoginReq req) {
        return ApiResponse.success(service.login(req));
    }

    /** 修改学生登录密码；首次使用手机号默认密码登录后应立即调用。 */
    @PostMapping("/profile/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody StudentPortalModels.ChangePasswordReq req) {
        service.changePassword(req);
        return ApiResponse.success();
    }
    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.success(service.dashboard());
    }

    @GetMapping("/homeworks")
    public ApiResponse<PageResult<Map<String, Object>>> homeworks(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(service.homeworks(pageNum, pageSize));
    }

    @GetMapping("/homeworks/{id}/download-url")
    public ApiResponse<Map<String, Object>> homeworkDownload(@PathVariable Long id, @RequestParam String type) {
        return ApiResponse.success(service.homeworkDownload(id, type, false));
    }

    /** 在完成学生和作业权限校验后，以同源响应返回文件内容供浏览器预览。 */
    @GetMapping("/homeworks/{id}/preview")
    public ResponseEntity<byte[]> homeworkPreview(@PathVariable Long id, @RequestParam String type) {
        StudentPortalService.HomeworkPreviewFile file = service.homeworkPreview(id, type);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentLength(file.content().length);
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok().headers(headers).body(file.content());
    }

    @PostMapping("/homeworks/{id}/submissions")
    public ApiResponse<Map<String, Object>> submitHomework(@PathVariable Long id,
            @Valid @RequestBody StudentPortalModels.HomeworkSubmitReq req) {
        return ApiResponse.success(service.submitHomework(id, req));
    }

    @GetMapping("/homeworks/{id}/submissions/download-url")
    public ApiResponse<Map<String, Object>> submissionDownload(@PathVariable Long id) {
        return ApiResponse.success(service.homeworkDownload(id, "SUBMISSION", true));
    }

    @PostMapping("/upload/presign-upload")
    public ApiResponse<UploadPresignRes> presignUpload(@Valid @RequestBody StudentPortalModels.UploadReq req) {
        return ApiResponse.success(service.presignUpload(req));
    }

    @GetMapping("/exams")
    public ApiResponse<PageResult<Map<String, Object>>> exams(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(service.exams(pageNum, pageSize));
    }

    @PostMapping("/exams/{id}/start")
    public ApiResponse<Map<String, Object>> startExam(@PathVariable Long id) {
        return ApiResponse.success(service.startExam(id));
    }

    @GetMapping("/exams/records/{recordId}/paper")
    public ApiResponse<Map<String, Object>> examPaper(@PathVariable Long recordId) {
        return ApiResponse.success(service.examPaper(recordId));
    }

    @PostMapping("/exams/records/{recordId}/submit")
    public ApiResponse<Map<String, Object>> submitExam(@PathVariable Long recordId,
            @Valid @RequestBody StudentPortalModels.ExamSubmitReq req) {
        return ApiResponse.success(service.submitExam(recordId, req));
    }

    @GetMapping("/exams/records/{recordId}/submission")
    public ApiResponse<Map<String, Object>> examSubmission(@PathVariable Long recordId) {
        return ApiResponse.success(service.examSubmission(recordId));
    }

    @GetMapping("/learning-plan/current")
    public ApiResponse<Map<String, Object>> learningPlanCurrent() {
        return ApiResponse.success(service.learningPlanCurrent());
    }

    @GetMapping("/learning-plan/current/calendar")
    public ApiResponse<List<Map<String, Object>>> learningCalendar() {
        return ApiResponse.success(service.learningCalendar());
    }
}
