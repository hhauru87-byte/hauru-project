package com.lzh.models.campus.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.DutyMapper;
import com.lzh.models.campus.pojo.entity.ClassDutyEntity;
import com.lzh.models.campus.pojo.entity.DutyScheduleCandidate;
import com.lzh.models.campus.pojo.vo.reqvo.DailyDutyItemReq;
import com.lzh.models.campus.pojo.vo.reqvo.DailyDutySaveReq;
import com.lzh.models.campus.pojo.vo.reqvo.DutyQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.DutySaveReq;
import com.lzh.models.campus.pojo.vo.resvo.DailyDutySlotVo;
import com.lzh.models.campus.pojo.vo.resvo.DailyDutyViewVo;
import com.lzh.models.campus.pojo.vo.resvo.DutyRecordVo;
import com.lzh.models.campus.service.DutyService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 值班 CRUD、日期面板和覆盖保存实现。 */
@Service
public class DutyServiceImpl implements DutyService {
    private static final String EVENING_CLASS = "EVENING_STUDY_CLASS";
    private static final String EVENING_CAMPUS = "EVENING_STUDY_CAMPUS";
    private static final String SELF_STUDY_CLASS = "SELF_STUDY_CLASS";
    private final DutyMapper dutyMapper;

    public DutyServiceImpl(DutyMapper dutyMapper) { this.dutyMapper = dutyMapper; }

    /** 分页查询全部班级值班和校区统一值班。 */
    @Override
    public PageResult<DutyRecordVo> queryDuties(DutyQueryReq query) {
        validateRange(query.getStartDate(), query.getEndDate());
        if (StringUtils.hasText(query.getDutyType())) query.setDutyType(query.getDutyType().trim().toUpperCase());
        long total = dutyMapper.countDuties(query);
        List<DutyRecordVo> rows = total == 0 ? List.of()
                : dutyMapper.selectDuties(query, query.getOffset(), query.getPageSize());
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, rows);
    }

    @Override public DutyRecordVo getDuty(Long id) { return requiredDuty(id); }

    /** 新增时由后端根据类型确定时间，禁止前端伪造时间段。 */
    @Override @Transactional(rollbackFor = Exception.class)
    public Long createDuty(DutySaveReq req) {
        ClassDutyEntity entity = validateAndBuild(req, null);
        if (dutyMapper.insertDuty(entity) != 1) throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "新增值班失败");
        return entity.getId();
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void updateDuty(Long id, DutySaveReq req) {
        requiredDuty(id);
        ClassDutyEntity entity = validateAndBuild(req, id); entity.setId(id);
        if (dutyMapper.updateDuty(entity) != 1) throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "修改值班失败");
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public void deleteDuty(Long id) {
        requiredDuty(id);
        if (dutyMapper.deleteDuty(id) != 1) throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "删除值班失败");
    }

    /** 从当天实际课表生成班级槽位，并按出现过的校区生成统一值班槽位。 */
    @Override
    public DailyDutyViewVo getDailyDuties(LocalDate dutyDate) {
        if (dutyDate == null) throw BusinessException.of(CommonCode.PARAM_ERROR, "值班日期不能为空");
        List<DutyScheduleCandidate> candidates = dutyMapper.selectDutyScheduleCandidates(dutyDate);
        List<DutyRecordVo> saved = dutyMapper.selectDutiesByDate(dutyDate);
        Map<String, DutyRecordVo> classSaved = new HashMap<>();
        Map<Long, DutyRecordVo> campusSaved = new HashMap<>();
        for (DutyRecordVo item : saved) {
            if (item.getClassId() == null) campusSaved.put(item.getCampusId(), item);
            else classSaved.put(item.getClassId() + ":" + item.getDutyType(), item);
        }

        List<DailyDutySlotVo> classSlots = new ArrayList<>();
        Map<Long, DutyScheduleCandidate> campuses = new java.util.LinkedHashMap<>();
        for (DutyScheduleCandidate candidate : candidates) {
            String dutyType = "SELF_STUDY".equals(candidate.getScheduleType()) ? SELF_STUDY_CLASS : EVENING_CLASS;
            classSlots.add(toSlot(candidate, dutyType,
                    classSaved.get(candidate.getClassId() + ":" + dutyType)));
            campuses.putIfAbsent(candidate.getCampusId(), candidate);
        }
        List<DailyDutySlotVo> campusSlots = campuses.values().stream()
                .map(item -> toSlot(item, EVENING_CAMPUS, campusSaved.get(item.getCampusId()))).toList();
        return new DailyDutyViewVo(dutyDate, classSlots, campusSlots);
    }

    /** 覆盖保存一天的最终排班；任一校验失败时由事务恢复原记录。 */
    @Override @Transactional(rollbackFor = Exception.class)
    public int saveDailyDuties(DailyDutySaveReq req) {
        List<DailyDutyItemReq> classItems = req.getClassDutyList() == null ? List.of() : req.getClassDutyList();
        List<DailyDutyItemReq> campusItems = req.getCampusDutyList() == null ? List.of() : req.getCampusDutyList();
        Map<Long, DutyScheduleCandidate> candidates = new HashMap<>();
        for (DutyScheduleCandidate item : dutyMapper.selectDutyScheduleCandidates(req.getDutyDate())) {
            candidates.put(item.getClassId(), item);
        }

        List<ClassDutyEntity> proposed = new ArrayList<>();
        Set<String> uniqueSlots = new HashSet<>();
        for (DailyDutyItemReq item : classItems) {
            DutyScheduleCandidate candidate = candidates.get(item.getClassId());
            if (candidate == null) throw BusinessException.of(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH, "该班当天没有上课或自习日程");
            String type = normalizeType(item.getDutyType());
            if (SELF_STUDY_CLASS.equals(type) && !"SELF_STUDY".equals(candidate.getScheduleType())
                    || EVENING_CLASS.equals(type) && !"CLASS".equals(candidate.getScheduleType())) {
                throw BusinessException.of(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH);
            }
            if (!EVENING_CLASS.equals(type) && !SELF_STUDY_CLASS.equals(type)) throw BusinessException.of(CommonCode.PARAM_ERROR, "班级值班类型不合法");
            if (!uniqueSlots.add("C:" + item.getClassId() + ":" + type)) throw BusinessException.of(CommonCode.CLASS_DUTY_DUPLICATE);
            proposed.add(entity(item, req.getDutyDate(), item.getClassId(), candidate.getCampusId(), type));
        }
        for (DailyDutyItemReq item : campusItems) {
            String type = normalizeType(item.getDutyType());
            if (!EVENING_CAMPUS.equals(type) || item.getCampusId() == null) throw BusinessException.of(CommonCode.PARAM_ERROR, "校区统一值班参数不合法");
            if (!uniqueSlots.add("P:" + item.getCampusId())) throw BusinessException.of(CommonCode.CLASS_DUTY_DUPLICATE, "该校区当天已有统一值班");
            proposed.add(entity(item, req.getDutyDate(), null, item.getCampusId(), type));
        }
        validateProposedConflicts(proposed);

        dutyMapper.deleteDutiesByDate(req.getDutyDate());
        int saved = 0;
        for (ClassDutyEntity entity : proposed) {
            validateTeacher(entity.getTeacherId());
            if (entity.getClassId() == null && dutyMapper.countCampus(entity.getCampusId()) == 0) {
                throw BusinessException.of(CommonCode.CAMPUS_NOT_FOUND);
            }
            if (dutyMapper.countTeacherConflict(entity.getTeacherId(), entity.getDutyDate(),
                    entity.getStartTime(), entity.getEndTime(), null) > 0) {
                throw BusinessException.of(CommonCode.CLASS_DUTY_TEACHER_CONFLICT);
            }
            saved += dutyMapper.insertDuty(entity);
        }
        if (saved != proposed.size()) throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "日期值班写入不完整");
        return saved;
    }

    private ClassDutyEntity validateAndBuild(DutySaveReq req, Long excludeId) {
        String type = normalizeType(req.getDutyType());
        Long campusId = req.getCampusId();
        if (EVENING_CAMPUS.equals(type)) {
            if (campusId == null || req.getClassId() != null || dutyMapper.countCampus(campusId) == 0)
                throw BusinessException.of(CommonCode.CAMPUS_NOT_FOUND, "校区统一值班必须选择有效校区");
        } else {
            DutyScheduleCandidate candidate = dutyMapper.selectDutyScheduleCandidates(req.getDutyDate()).stream()
                    .filter(item -> item.getClassId().equals(req.getClassId())).findFirst()
                    .orElseThrow(() -> BusinessException.of(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH));
            campusId = candidate.getCampusId();
            if (SELF_STUDY_CLASS.equals(type) && !"SELF_STUDY".equals(candidate.getScheduleType())
                    || EVENING_CLASS.equals(type) && !"CLASS".equals(candidate.getScheduleType()))
                throw BusinessException.of(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH);
        }
        if (!EVENING_CAMPUS.equals(type) && !EVENING_CLASS.equals(type) && !SELF_STUDY_CLASS.equals(type)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "值班类型不合法");
        }
        if (dutyMapper.countDuplicateDuty(req.getClassId(), campusId, req.getDutyDate(), type, excludeId) > 0) {
            throw BusinessException.of(CommonCode.CLASS_DUTY_DUPLICATE);
        }
        validateTeacher(req.getTeacherId());
        ClassDutyEntity entity = entity(req.getClassId(), campusId, req.getTeacherId(), req.getDutyDate(), type, req.getRemark());
        if (dutyMapper.countTeacherConflict(entity.getTeacherId(), entity.getDutyDate(), entity.getStartTime(), entity.getEndTime(), excludeId) > 0)
            throw BusinessException.of(CommonCode.CLASS_DUTY_TEACHER_CONFLICT);
        return entity;
    }

    private void validateProposedConflicts(List<ClassDutyEntity> items) {
        for (int i = 0; i < items.size(); i++) for (int j = i + 1; j < items.size(); j++) {
            ClassDutyEntity a = items.get(i), b = items.get(j);
            if (a.getTeacherId().equals(b.getTeacherId()) && a.getStartTime().compareTo(b.getEndTime()) < 0
                    && a.getEndTime().compareTo(b.getStartTime()) > 0)
                throw BusinessException.of(CommonCode.CLASS_DUTY_TEACHER_CONFLICT);
        }
    }

    private ClassDutyEntity entity(DailyDutyItemReq item, LocalDate date, Long classId, Long campusId, String type) {
        return entity(classId, campusId, item.getTeacherId(), date, type, item.getRemark());
    }
    private ClassDutyEntity entity(Long classId, Long campusId, Long teacherId, LocalDate date, String type, String remark) {
        ClassDutyEntity entity = new ClassDutyEntity(); entity.setClassId(classId); entity.setCampusId(campusId);
        entity.setTeacherId(teacherId); entity.setDutyDate(date); entity.setDutyType(type);
        if (SELF_STUDY_CLASS.equals(type)) { entity.setStartTime("09:00"); entity.setEndTime("18:00"); }
        else if (EVENING_CLASS.equals(type)) { entity.setStartTime("19:00"); entity.setEndTime("21:00"); }
        else { entity.setStartTime("21:00"); entity.setEndTime("22:30"); }
        entity.setRemark(StringUtils.hasText(remark) ? remark.trim() : null); return entity;
    }

    private DailyDutySlotVo toSlot(DutyScheduleCandidate candidate, String type, DutyRecordVo saved) {
        DailyDutySlotVo slot = new DailyDutySlotVo(); slot.setClassId(EVENING_CAMPUS.equals(type) ? null : candidate.getClassId());
        slot.setClassPeriod(EVENING_CAMPUS.equals(type) ? null : candidate.getClassPeriod()); slot.setCampusId(candidate.getCampusId());
        slot.setCampusLocation(candidate.getCampusLocation()); slot.setScheduleType(candidate.getScheduleType()); slot.setDutyType(type);
        ClassDutyEntity times = entity(slot.getClassId(), slot.getCampusId(), 0L, LocalDate.now(), type, null);
        slot.setStartTime(times.getStartTime()); slot.setEndTime(times.getEndTime());
        if (saved != null) { slot.setId(saved.getId()); slot.setTeacherId(saved.getTeacherId()); slot.setTeacherName(saved.getTeacherName()); slot.setRemark(saved.getRemark()); }
        return slot;
    }

    private void validateTeacher(Long teacherId) { if (teacherId == null || dutyMapper.countActiveTeacher(teacherId) == 0) throw BusinessException.of(CommonCode.CLASS_TEACHER_INVALID); }
    private String normalizeType(String type) { return type == null ? "" : type.trim().toUpperCase(); }
    private DutyRecordVo requiredDuty(Long id) { DutyRecordVo value = dutyMapper.selectDutyById(id); if (value == null) throw BusinessException.of(CommonCode.CLASS_DUTY_NOT_FOUND); return value; }
    private void validateRange(LocalDate start, LocalDate end) { if (start != null && end != null && start.isAfter(end)) throw BusinessException.of(CommonCode.PARAM_ERROR, "值班日期范围不合法"); }
}
