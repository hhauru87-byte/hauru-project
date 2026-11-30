package com.lzh.models.homework.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkAnswerReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkCreateReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkQueryReq;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkClassOptionVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkLessonVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkPrepareVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkRecordVo;
import com.lzh.models.homework.service.HomeworkService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 管理端作业发布 RESTful 接口。
 *
 * <p>完整访问前缀为 {@code /yq-admin/api/homeworks}。</p>
 */
@Validated
@RestController
@RequestMapping("/api/homeworks")
public class HomeworkController {

    private final HomeworkService homeworkService;

    public HomeworkController(HomeworkService homeworkService) {
        this.homeworkService = homeworkService;
    }

    /** 分页查询作业：GET /api/homeworks。 */
    @GetMapping
    @RequirePermission(PermissionCodes.HOMEWORK_LIST)
    public ApiResponse<PageResult<HomeworkRecordVo>> query(@Valid HomeworkQueryReq query) {
        return ApiResponse.success(homeworkService.query(query));
    }

    /** 查询作业详情：GET /api/homeworks/{id}。 */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.HOMEWORK_DETAIL)
    public ApiResponse<HomeworkRecordVo> get(@PathVariable("id") Long id) {
        return ApiResponse.success(homeworkService.get(id));
    }

    /** 查询发布作业可选班级，并同步携带其课程信息。 */
    @GetMapping("/options")
    @RequirePermission(PermissionCodes.HOMEWORK_OPTIONS)
    public ApiResponse<List<HomeworkClassOptionVo>> options() {
        return ApiResponse.success(homeworkService.classOptions());
    }

    /** 查询班级正常上课日；自习、休息与节假日不会返回。 */
    @GetMapping("/available-lessons")
    @RequirePermission(PermissionCodes.HOMEWORK_PREPARE)
    public ApiResponse<List<HomeworkLessonVo>> availableLessons(
            @NotNull(message = "班级不能为空") @Positive(message = "班级ID不合法")
            @RequestParam Long classId) {
        return ApiResponse.success(homeworkService.availableLessons(classId));
    }

    /** 按班级和正常上课日生成可信的作业发布预填信息。 */
    @GetMapping("/prepare")
    @RequirePermission(PermissionCodes.HOMEWORK_PREPARE)
    public ApiResponse<HomeworkPrepareVo> prepare(
            @NotNull(message = "班级不能为空") @Positive(message = "班级ID不合法")
            @RequestParam Long classId,
            @NotNull(message = "作业日期不能为空")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @RequestParam LocalDate homeworkDate) {
        return ApiResponse.success(homeworkService.prepare(classId, homeworkDate));
    }

    /** 发布作业：POST /api/homeworks。 */
    @PostMapping
    @RequirePermission(PermissionCodes.HOMEWORK_CREATE)
    public ApiResponse<Long> create(@Valid @RequestBody HomeworkCreateReq req) {
        return ApiResponse.success(homeworkService.create(req));
    }

    /** 发布或替换答案文件：PUT /api/homeworks/{id}/answer。 */
    @PutMapping("/{id}/answer")
    @RequirePermission(PermissionCodes.HOMEWORK_ANSWER)
    public ApiResponse<Void> publishAnswer(@PathVariable("id") Long id,
                                           @Valid @RequestBody HomeworkAnswerReq req) {
        homeworkService.publishAnswer(id, req);
        return ApiResponse.success();
    }

    /** 删除无学生提交记录的作业：DELETE /api/homeworks/{id}。 */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.HOMEWORK_DELETE)
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        homeworkService.delete(id);
        return ApiResponse.success();
    }
}
