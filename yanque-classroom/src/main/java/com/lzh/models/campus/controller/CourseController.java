package com.lzh.models.campus.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.campus.pojo.vo.reqvo.CourseCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailPositionReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailUpdateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseUpdateReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseClassVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseDetailVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseTeacherVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseVo;
import com.lzh.models.campus.service.CourseService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 课程管理 RESTful 接口。
 *
 * <p>课程详情作为课程的子资源，统一位于 {@code /api/courses/{courseId}/details}。</p>
 */
@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /** 分页查询课程：GET /api/courses。 */
    @GetMapping
    @RequirePermission(PermissionCodes.COURSE_LIST)
    public ApiResponse<PageResult<CourseVo>> queryCourses(@Valid CourseQueryReq query) {
        return ApiResponse.success(courseService.queryCourses(query));
    }

    /** 查询课程详情：GET /api/courses/{id}。 */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.COURSE_DETAIL)
    public ApiResponse<CourseVo> getCourse(@PathVariable("id") Long id) {
        return ApiResponse.success(courseService.getCourse(id));
    }

    /** 新增课程：POST /api/courses。 */
    @PostMapping
    @RequirePermission(PermissionCodes.COURSE_CREATE)
    public ApiResponse<Long> createCourse(@Valid @RequestBody CourseCreateReq req) {
        return ApiResponse.success(courseService.createCourse(req));
    }

    /** 修改课程：PUT /api/courses/{id}。 */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.COURSE_UPDATE)
    public ApiResponse<Void> updateCourse(@PathVariable("id") Long id,
                                          @Valid @RequestBody CourseUpdateReq req) {
        courseService.updateCourse(id, req);
        return ApiResponse.success();
    }

    /** 删除课程：DELETE /api/courses/{id}。 */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.COURSE_DELETE)
    public ApiResponse<Void> deleteCourse(@PathVariable("id") Long id) {
        courseService.deleteCourse(id);
        return ApiResponse.success();
    }

    /** 查询课程大纲：GET /api/courses/{courseId}/details。 */
    @GetMapping("/{courseId}/details")
    @RequirePermission(PermissionCodes.COURSE_DETAIL_LIST)
    public ApiResponse<List<CourseDetailVo>> listDetails(@PathVariable("courseId") Long courseId) {
        return ApiResponse.success(courseService.listCourseDetails(courseId));
    }

    /** 查询单条课程大纲：GET /api/courses/{courseId}/details/{detailId}。 */
    @GetMapping("/{courseId}/details/{detailId}")
    @RequirePermission(PermissionCodes.COURSE_DETAIL_ITEM)
    public ApiResponse<CourseDetailVo> getDetail(@PathVariable("courseId") Long courseId,
                                                 @PathVariable("detailId") Long detailId) {
        return ApiResponse.success(courseService.getCourseDetail(courseId, detailId));
    }

    /** 在指定位置新增课程大纲：POST /api/courses/{courseId}/details。 */
    @PostMapping("/{courseId}/details")
    @RequirePermission(PermissionCodes.COURSE_DETAIL_CREATE)
    public ApiResponse<Long> createDetail(@PathVariable("courseId") Long courseId,
                                          @Valid @RequestBody CourseDetailCreateReq req) {
        return ApiResponse.success(courseService.createCourseDetail(courseId, req));
    }

    /** 修改课程大纲：PUT /api/courses/{courseId}/details/{detailId}。 */
    @PutMapping("/{courseId}/details/{detailId}")
    @RequirePermission(PermissionCodes.COURSE_DETAIL_UPDATE)
    public ApiResponse<Void> updateDetail(@PathVariable("courseId") Long courseId,
                                          @PathVariable("detailId") Long detailId,
                                          @Valid @RequestBody CourseDetailUpdateReq req) {
        courseService.updateCourseDetail(courseId, detailId, req);
        return ApiResponse.success();
    }

    /** 调整课程大纲顺序：PUT /api/courses/{courseId}/details/{detailId}/position。 */
    @PutMapping("/{courseId}/details/{detailId}/position")
    @RequirePermission(PermissionCodes.COURSE_DETAIL_REORDER)
    public ApiResponse<Void> moveDetail(@PathVariable("courseId") Long courseId,
                                        @PathVariable("detailId") Long detailId,
                                        @Valid @RequestBody CourseDetailPositionReq req) {
        courseService.moveCourseDetail(courseId, detailId, req);
        return ApiResponse.success();
    }

    /** 删除课程大纲：DELETE /api/courses/{courseId}/details/{detailId}。 */
    @DeleteMapping("/{courseId}/details/{detailId}")
    @RequirePermission(PermissionCodes.COURSE_DETAIL_DELETE)
    public ApiResponse<Void> deleteDetail(@PathVariable("courseId") Long courseId,
                                          @PathVariable("detailId") Long detailId) {
        courseService.deleteCourseDetail(courseId, detailId);
        return ApiResponse.success();
    }

    /** 查询关联班级：GET /api/courses/{id}/classes。 */
    @GetMapping("/{id}/classes")
    @RequirePermission(PermissionCodes.COURSE_RELATION_LIST)
    public ApiResponse<List<CourseClassVo>> listClasses(@PathVariable("id") Long id) {
        return ApiResponse.success(courseService.listCourseClasses(id));
    }

    /** 查询实际授课讲师：GET /api/courses/{id}/teachers。 */
    @GetMapping("/{id}/teachers")
    @RequirePermission(PermissionCodes.COURSE_RELATION_LIST)
    public ApiResponse<List<CourseTeacherVo>> listTeachers(@PathVariable("id") Long id) {
        return ApiResponse.success(courseService.listCourseTeachers(id));
    }

    /** 导出课表：GET /api/courses/{id}/schedule.xlsx。 */
    @GetMapping("/{id}/schedule.xlsx")
    @RequirePermission(PermissionCodes.COURSE_EXPORT)
    public ResponseEntity<byte[]> exportSchedule(@PathVariable("id") Long id) {
        CourseVo course = courseService.getCourse(id);
        byte[] content = courseService.exportSchedule(id);
        String fileName = course.getCourseName().replaceAll("[\\\\/:*?\"<>|]", "_") + "-课表.xlsx";
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentLength(content.length)
                .body(content);
    }
}
