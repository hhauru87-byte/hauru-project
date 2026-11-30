package com.lzh.models.campus.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.campus.pojo.vo.reqvo.CourseHomeworkTemplateSaveReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseHomeworkTemplateVo;
import com.lzh.models.campus.service.CourseHomeworkTemplateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 课程作业标准 RESTful 子资源接口。 */
@RestController
@RequestMapping("/api/courses/{courseId}/homework-templates")
public class CourseHomeworkTemplateController {

    private final CourseHomeworkTemplateService service;

    public CourseHomeworkTemplateController(CourseHomeworkTemplateService service) {
        this.service = service;
    }

    /** 查询某课程的全部作业标准。 */
    @GetMapping
    @RequirePermission(PermissionCodes.HOMEWORK_TEMPLATE_LIST)
    public ApiResponse<List<CourseHomeworkTemplateVo>> list(@PathVariable Long courseId) {
        return ApiResponse.success(service.list(courseId));
    }

    /** 查询指定作业标准。 */
    @GetMapping("/{templateId}")
    @RequirePermission(PermissionCodes.HOMEWORK_TEMPLATE_DETAIL)
    public ApiResponse<CourseHomeworkTemplateVo> get(@PathVariable Long courseId,
                                                      @PathVariable Long templateId) {
        return ApiResponse.success(service.get(courseId, templateId));
    }

    /** 新增作业标准。 */
    @PostMapping
    @RequirePermission(PermissionCodes.HOMEWORK_TEMPLATE_WRITE)
    public ApiResponse<Long> create(@PathVariable Long courseId,
                                    @Valid @RequestBody CourseHomeworkTemplateSaveReq req) {
        return ApiResponse.success(service.create(courseId, req));
    }

    /** 替换文件、维度、状态或备注。 */
    @PutMapping("/{templateId}")
    @RequirePermission(PermissionCodes.HOMEWORK_TEMPLATE_WRITE)
    public ApiResponse<Void> update(@PathVariable Long courseId, @PathVariable Long templateId,
                                    @Valid @RequestBody CourseHomeworkTemplateSaveReq req) {
        service.update(courseId, templateId, req);
        return ApiResponse.success();
    }

    /** 删除课程与标准文件的数据库关联。 */
    @DeleteMapping("/{templateId}")
    @RequirePermission(PermissionCodes.HOMEWORK_TEMPLATE_DELETE)
    public ApiResponse<Void> delete(@PathVariable Long courseId, @PathVariable Long templateId) {
        service.delete(courseId, templateId);
        return ApiResponse.success();
    }
}
