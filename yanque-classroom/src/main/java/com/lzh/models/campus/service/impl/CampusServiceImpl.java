package com.lzh.models.campus.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.CampusMapper;
import com.lzh.models.campus.pojo.entity.CampusEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CampusCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CampusQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.CampusUpdateReq;
import com.lzh.models.campus.pojo.vo.resvo.CampusVo;
import com.lzh.models.campus.service.CampusService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 校区业务实现，负责分页、输入规范化以及删除引用保护。
 */
@Service
public class CampusServiceImpl implements CampusService {

    private final CampusMapper campusMapper;

    public CampusServiceImpl(CampusMapper campusMapper) {
        this.campusMapper = campusMapper;
    }

    /** 查询前清理筛选条件两端空格，再按总数和明细两步分页。 */
    @Override
    public PageResult<CampusVo> queryCampuses(CampusQueryReq query) {
        query.setCampusLocation(normalizeOptional(query.getCampusLocation()));
        query.setManagerName(normalizeOptional(query.getManagerName()));
        query.setManagerPhone(normalizeOptional(query.getManagerPhone()));

        long total = campusMapper.countByCondition(query);
        if (total == 0) {
            return new PageResult<>(query.getPageNum(), query.getPageSize(), 0L, List.of());
        }

        List<CampusVo> campuses = campusMapper
                .selectByCondition(query, query.getOffset(), query.getPageSize())
                .stream()
                .map(this::toVo)
                .toList();
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, campuses);
    }

    /** 查询必须存在的校区详情。 */
    @Override
    public CampusVo getCampus(Long id) {
        return toVo(getRequiredCampus(id));
    }

    /** 新增前统一去除文本两端空格。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCampus(CampusCreateReq req) {
        CampusEntity campus = new CampusEntity();
        campus.setCampusLocation(req.getCampusLocation().trim());
        campus.setManagerName(req.getManagerName().trim());
        campus.setManagerPhone(req.getManagerPhone().trim());

        if (campusMapper.insert(campus) != 1) {
            throw BusinessException.of(CommonCode.CAMPUS_OPERATION_FAILED, "新增校区失败");
        }
        return campus.getId();
    }

    /** 修改时只更新传入字段，并拒绝空请求或空白必填字段。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCampus(Long id, CampusUpdateReq req) {
        getRequiredCampus(id);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的校区字段");
        }

        validateRequiredText(req.getCampusLocation(), "校区地点不能为空");
        validateRequiredText(req.getManagerName(), "负责人不能为空");
        validateRequiredText(req.getManagerPhone(), "负责人电话不能为空");

        CampusEntity campus = new CampusEntity();
        campus.setId(id);
        campus.setCampusLocation(trimNullable(req.getCampusLocation()));
        campus.setManagerName(trimNullable(req.getManagerName()));
        campus.setManagerPhone(trimNullable(req.getManagerPhone()));

        if (campusMapper.updateById(campus) != 1) {
            throw BusinessException.of(CommonCode.CAMPUS_OPERATION_FAILED, "修改校区失败");
        }
    }

    /**
     * 删除前检查业务引用。数据库当前没有外键约束，因此由业务层阻止产生孤儿数据。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCampus(Long id) {
        getRequiredCampus(id);
        if (campusMapper.countBusinessReferences(id) > 0) {
            throw BusinessException.of(CommonCode.CAMPUS_IN_USE,
                    "校区已被班级、值班或宿舍楼使用，不能删除");
        }
        if (campusMapper.deleteById(id) != 1) {
            throw BusinessException.of(CommonCode.CAMPUS_OPERATION_FAILED, "删除校区失败");
        }
    }

    /** 查询必须存在的校区，不存在时返回明确业务错误。 */
    private CampusEntity getRequiredCampus(Long id) {
        CampusEntity campus = campusMapper.selectById(id);
        if (campus == null) {
            throw BusinessException.of(CommonCode.CAMPUS_NOT_FOUND);
        }
        return campus;
    }

    /** 可选筛选条件为空白时转换为 null，避免生成无意义的 LIKE 条件。 */
    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /** 更新必填字段时，不允许用空字符串覆盖已有值。 */
    private void validateRequiredText(String value, String message) {
        if (value != null && !StringUtils.hasText(value)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, message);
        }
    }

    /** 只处理实际传入的字段。 */
    private String trimNullable(String value) {
        return value == null ? null : value.trim();
    }

    /** 将数据库实体转换为对外响应对象。 */
    private CampusVo toVo(CampusEntity campus) {
        CampusVo campusVo = new CampusVo();
        BeanUtils.copyProperties(campus, campusVo);
        return campusVo;
    }
}
