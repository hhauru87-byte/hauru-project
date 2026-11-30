package com.lzh.models.campus.controller;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.campus.pojo.vo.reqvo.CampusCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CampusQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.CampusUpdateReq;
import com.lzh.models.campus.pojo.vo.resvo.CampusVo;
import com.lzh.models.campus.service.CampusService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校区管理 RESTful 接口。
 *
 * <p>完整访问前缀为 {@code /yq-admin/api/campuses}。</p>
 */
@RestController
@RequestMapping("/api/campuses")
public class CampusController {

    private final CampusService campusService;

    public CampusController(CampusService campusService) {
        this.campusService = campusService;
    }

    /** 分页查询校区：GET /api/campuses。 */
    @GetMapping
    @RequirePermission(PermissionCodes.CAMPUS_LIST)
    public ApiResponse<PageResult<CampusVo>> queryCampuses(@Valid CampusQueryReq query) {
        return ApiResponse.success(campusService.queryCampuses(query));
    }

    /** 查询校区详情：GET /api/campuses/{id}。 */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCodes.CAMPUS_DETAIL)
    public ApiResponse<CampusVo> getCampus(@PathVariable("id") Long id) {
        return ApiResponse.success(campusService.getCampus(id));
    }

    /** 新增校区：POST /api/campuses。 */
    @PostMapping
    @RequirePermission(PermissionCodes.CAMPUS_CREATE)
    public ApiResponse<Long> createCampus(@Valid @RequestBody CampusCreateReq req) {
        return ApiResponse.success(campusService.createCampus(req));
    }

    /** 修改校区：PUT /api/campuses/{id}。 */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCodes.CAMPUS_UPDATE)
    public ApiResponse<Void> updateCampus(@PathVariable("id") Long id,
                                          @Valid @RequestBody CampusUpdateReq req) {
        campusService.updateCampus(id, req);
        return ApiResponse.success();
    }

    /** 删除校区：DELETE /api/campuses/{id}。 */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCodes.CAMPUS_DELETE)
    public ApiResponse<Void> deleteCampus(@PathVariable("id") Long id) {
        campusService.deleteCampus(id);
        return ApiResponse.success();
    }
}
