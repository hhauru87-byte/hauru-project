package com.lzh.models.campus.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.campus.pojo.vo.reqvo.DailyDutySaveReq;
import com.lzh.models.campus.pojo.vo.reqvo.DutyQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.DutySaveReq;
import com.lzh.models.campus.pojo.vo.resvo.DailyDutyViewVo;
import com.lzh.models.campus.pojo.vo.resvo.DutyRecordVo;
import com.lzh.models.campus.service.DutyService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** 全局值班管理 RESTful 接口。 */
@RestController
@RequestMapping("/api/duties")
public class DutyController {
    private final DutyService dutyService;
    public DutyController(DutyService dutyService) { this.dutyService = dutyService; }

    @GetMapping @RequirePermission(PermissionCodes.DUTY_LIST)
    public ApiResponse<PageResult<DutyRecordVo>> query(@Valid DutyQueryReq query) { return ApiResponse.success(dutyService.queryDuties(query)); }
    @GetMapping("/{id}") @RequirePermission(PermissionCodes.DUTY_DETAIL)
    public ApiResponse<DutyRecordVo> get(@PathVariable Long id) { return ApiResponse.success(dutyService.getDuty(id)); }
    @PostMapping @RequirePermission(PermissionCodes.DUTY_CREATE)
    public ApiResponse<Long> create(@Valid @RequestBody DutySaveReq req) { return ApiResponse.success(dutyService.createDuty(req)); }
    @PutMapping("/{id}") @RequirePermission(PermissionCodes.DUTY_UPDATE)
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody DutySaveReq req) { dutyService.updateDuty(id, req); return ApiResponse.success(); }
    @DeleteMapping("/{id}") @RequirePermission(PermissionCodes.DUTY_DELETE)
    public ApiResponse<Void> delete(@PathVariable Long id) { dutyService.deleteDuty(id); return ApiResponse.success(); }
    /** 日期面板使用具体子资源名，避免与数值 id 路径混淆。 */
    @GetMapping("/daily") @RequirePermission(PermissionCodes.DUTY_DAILY)
    public ApiResponse<DailyDutyViewVo> daily(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dutyDate) { return ApiResponse.success(dutyService.getDailyDuties(dutyDate)); }
    @PutMapping("/daily") @RequirePermission(PermissionCodes.DUTY_DAILY_SAVE)
    public ApiResponse<Integer> saveDaily(@Valid @RequestBody DailyDutySaveReq req) { return ApiResponse.success(dutyService.saveDailyDuties(req)); }
}
