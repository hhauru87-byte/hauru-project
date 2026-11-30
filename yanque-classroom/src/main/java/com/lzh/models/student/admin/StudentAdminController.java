package com.lzh.models.student.admin;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 学生管理 REST 接口；分班关系写入 student.class_id。 */
@RestController
@RequestMapping("/api/students")
public class StudentAdminController {
    private final StudentAdminService service;
    public StudentAdminController(StudentAdminService service) { this.service = service; }

    @GetMapping @RequirePermission(PermissionCodes.STUDENT_READ)
    public ApiResponse<PageResult<Map<String, Object>>> students(@RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status, @RequestParam(required = false) String assignmentStatus) {
        return ApiResponse.success(service.students(pageNum, pageSize, keyword, status, assignmentStatus));
    }
    @GetMapping("/{id}/class-options") @RequirePermission(PermissionCodes.STUDENT_READ)
    public ApiResponse<List<Map<String, Object>>> classOptions(@PathVariable Long id) { return ApiResponse.success(service.classOptions(id)); }
    @PutMapping("/{id}/class") @RequirePermission(PermissionCodes.STUDENT_ASSIGN_CLASS)
    public ApiResponse<Void> assignClass(@PathVariable Long id, @RequestBody StudentAdminModels.AssignClassReq req) {
        service.assignClass(id, req.getClassId()); return ApiResponse.success();
    }
    @PutMapping("/{id}/status") @RequirePermission(PermissionCodes.STUDENT_WRITE)
    public ApiResponse<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody StudentAdminModels.StatusReq req) {
        service.changeStatus(id, req.getStatus()); return ApiResponse.success();
    }
}
