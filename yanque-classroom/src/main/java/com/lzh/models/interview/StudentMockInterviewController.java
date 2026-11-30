package com.lzh.models.interview;

import com.lzh.comon.apires.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

/** 学生端模拟面试、文本问答和复盘查询接口。 */
@RestController
@RequestMapping("/student")
public class StudentMockInterviewController {
    private final MockInterviewService service;
    private final RecordingInterviewReviewService recordingService;
    private final MockInterviewVoiceAnswerService voiceAnswerService;
    private final DoubaoTtsClient tts;

    public StudentMockInterviewController(MockInterviewService service,
            RecordingInterviewReviewService recordingService,
            MockInterviewVoiceAnswerService voiceAnswerService, DoubaoTtsClient tts) {
        this.service = service;
        this.recordingService = recordingService;
        this.voiceAnswerService = voiceAnswerService;
        this.tts = tts;
    }

    @GetMapping("/mock-interview/capabilities")
    public ApiResponse<Map<String, Object>> capabilities() { return ApiResponse.success(service.capabilities()); }

    @PostMapping("/resume")
    public ApiResponse<Map<String, Object>> saveResume(@Valid @RequestBody MockInterviewModels.SaveResumeReq req) {
        return ApiResponse.success(service.saveResume(req));
    }

    @GetMapping("/resume")
    public ApiResponse<Map<String, Object>> resume() { return ApiResponse.success(service.resume()); }

    @PostMapping("/mock-interview/sessions")
    public ApiResponse<Map<String, Object>> createSession() { return ApiResponse.success(service.createSession()); }

    @GetMapping("/mock-interview/profile")
    public ApiResponse<Map<String, Object>> latestProfile() { return ApiResponse.success(service.latestProfile()); }

    @GetMapping("/mock-interview/sessions")
    public ApiResponse<List<Map<String, Object>>> sessions() { return ApiResponse.success(service.sessions()); }

    @GetMapping("/mock-interview/sessions/{id}")
    public ApiResponse<Map<String, Object>> session(@PathVariable Long id) { return ApiResponse.success(service.session(id)); }

    @PostMapping("/mock-interview/sessions/{id}/start")
    public ApiResponse<Map<String, Object>> start(@PathVariable Long id) { return ApiResponse.success(service.start(id)); }

    @PostMapping("/mock-interview/sessions/{id}/answers")
    public ApiResponse<Map<String, Object>> answer(@PathVariable Long id,
            @Valid @RequestBody MockInterviewModels.AnswerReq req) {
        return ApiResponse.success(service.answer(id, req));
    }

    @PostMapping("/mock-interview/sessions/{id}/voice-answers")
    public ApiResponse<Map<String, Object>> submitVoiceAnswer(@PathVariable Long id,
            @Valid @RequestBody MockInterviewModels.VoiceAnswerReq req) {
        return ApiResponse.success(voiceAnswerService.submit(id, req));
    }

    @GetMapping("/mock-interview/voice-answers/{id}")
    public ApiResponse<Map<String, Object>> voiceAnswer(@PathVariable Long id) {
        return ApiResponse.success(voiceAnswerService.detail(id));
    }

    /** 返回豆包合成的 MP3；前端直接播放，不把供应商密钥暴露给浏览器。 */
    @PostMapping(value = "/mock-interview/tts", produces = "audio/mpeg")
    public ResponseEntity<byte[]> synthesize(@Valid @RequestBody MockInterviewModels.TtsReq req) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .cacheControl(CacheControl.noStore())
                .body(tts.synthesize(req.getText()));
    }

    @PostMapping("/mock-interview/sessions/{id}/finish")
    public ApiResponse<Map<String, Object>> finish(@PathVariable Long id) { return ApiResponse.success(service.finish(id)); }

    @GetMapping("/interview-reviews")
    public ApiResponse<List<Map<String, Object>>> reviews() { return ApiResponse.success(service.reviews()); }

    @GetMapping("/interview-reviews/{id}")
    public ApiResponse<Map<String, Object>> review(@PathVariable Long id) { return ApiResponse.success(service.review(id)); }

    @PostMapping("/interview-reviews")
    public ApiResponse<Map<String, Object>> createRecordingReview(
            @Valid @RequestBody MockInterviewModels.CreateRecordingReviewReq req) {
        return ApiResponse.success(recordingService.create(req));
    }

    @PostMapping("/interview-reviews/{id}/transcribe")
    public ApiResponse<Map<String, Object>> transcribeRecording(@PathVariable Long id) {
        return ApiResponse.success(recordingService.startTranscription(id));
    }

    @PostMapping("/interview-reviews/{id}/report")
    public ApiResponse<Map<String, Object>> retryRecordingReport(@PathVariable Long id) {
        return ApiResponse.success(recordingService.retryReport(id));
    }
}
