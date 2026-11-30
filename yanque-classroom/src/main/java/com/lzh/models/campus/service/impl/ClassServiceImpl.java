package com.lzh.models.campus.service.impl;

import com.alibaba.fastjson2.JSON;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.ClassMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.ClassDutyEntity;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleRule;
import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.vo.reqvo.ClassCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassDutySaveReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleAdjustReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleGenerateReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleTeacherReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherAssignmentReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherBatchReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassUpdateReq;
import com.lzh.models.campus.pojo.vo.reqvo.TemporaryLessonReq;
import com.lzh.models.campus.pojo.vo.resvo.ClassDutyVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassLecturerVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassOptionsVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleSummaryVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassStageVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassVo;
import com.lzh.models.campus.service.ClassService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 班级管理业务实现。
 *
 * <p>班主任是班级主表的直接关系；讲师不是班级固定字段，而是按课程阶段写入实际课表。
 * 这样一个班级可以由多名讲师分阶段授课，同时不会维护一份与课表不一致的冗余关系。</p>
 */
@Service
public class ClassServiceImpl implements ClassService {

    private static final String HEAD_TEACHER_ROLE = "HEAD_TEACHER";
    private static final String TEACHER_ROLE = "TEACHER";
    private static final String OFFLINE = "OFFLINE";
    private static final String RULE_KEY = "teaching.schedule.rule";

    private static final String TYPE_CLASS = "CLASS";
    private static final String TYPE_SELF_STUDY = "SELF_STUDY";
    private static final String TYPE_REST = "REST";
    private static final String TYPE_HOLIDAY = "HOLIDAY";

    private static final String DUTY_EVENING_CLASS = "EVENING_STUDY_CLASS";
    private static final String DUTY_SELF_STUDY = "SELF_STUDY_CLASS";
    private static final int MAX_GENERATION_DAYS = 10_000;

    private final ClassMapper classMapper;
    private final CourseMapper courseMapper;

    public ClassServiceImpl(ClassMapper classMapper, CourseMapper courseMapper) {
        this.classMapper = classMapper;
        this.courseMapper = courseMapper;
    }

    /** 分页查询班级，并返回校区、课程、班主任及课表统计。 */
    @Override
    public PageResult<ClassVo> queryClasses(ClassQueryReq query) {
        query.setKeyword(normalizeOptional(query.getKeyword()));
        long total = classMapper.countClasses(query);
        List<ClassVo> list = total == 0 ? Collections.emptyList()
                : classMapper.selectClasses(query, query.getOffset(), query.getPageSize())
                .stream().map(this::toClassVo).toList();
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, list);
    }

    /** 查询班级主资料；不存在时返回明确业务错误。 */
    @Override
    public ClassVo getClass(Long id) {
        return toClassVo(getRequiredClass(id));
    }

    /** 新建班级前校验校区、课程和班主任关系。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createClass(ClassCreateReq req) {
        validateRelations(req.getCampusId(), req.getCourseId(), req.getHeadTeacherId());
        ClassEntity entity = new ClassEntity();
        entity.setClassPeriod(req.getClassPeriod().trim());
        entity.setHeadTeacherId(req.getHeadTeacherId());
        entity.setCampusId(req.getCampusId());
        entity.setCourseId(req.getCourseId());
        if (classMapper.insertClass(entity) != 1) {
            throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "新增班级失败");
        }
        return entity.getId();
    }

    /**
     * 修改班级资料。已有课表时不能换课程，已有值班时不能换校区，防止关联数据语义错位。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateClass(Long id, ClassUpdateReq req) {
        ClassEntity current = getRequiredClassForUpdate(id);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的班级字段");
        }
        if (req.getClassPeriod() != null && !StringUtils.hasText(req.getClassPeriod())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "班级期数不能为空");
        }
        if (req.getCourseId() != null && !req.getCourseId().equals(current.getCourseId())
                && classMapper.countClassSchedules(id) > 0) {
            throw BusinessException.of(CommonCode.CLASS_COURSE_CHANGE_FORBIDDEN);
        }
        if (req.getCampusId() != null && !req.getCampusId().equals(current.getCampusId())
                && classMapper.countClassDuties(id) > 0) {
            throw BusinessException.of(CommonCode.CLASS_CAMPUS_CHANGE_FORBIDDEN);
        }

        Long campusId = req.getCampusId() == null ? current.getCampusId() : req.getCampusId();
        Long courseId = req.getCourseId() == null ? current.getCourseId() : req.getCourseId();
        Long headTeacherId = req.getHeadTeacherId() == null
                ? current.getHeadTeacherId() : req.getHeadTeacherId();
        validateRelations(campusId, courseId, headTeacherId);

        ClassEntity update = new ClassEntity();
        update.setId(id);
        update.setClassPeriod(req.getClassPeriod() == null ? null : req.getClassPeriod().trim());
        update.setHeadTeacherId(req.getHeadTeacherId());
        update.setCampusId(req.getCampusId());
        update.setCourseId(req.getCourseId());
        if (classMapper.updateClass(update) != 1) {
            throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "修改班级失败");
        }
    }

    /** 有实际课表或值班数据时拒绝删除班级，避免留下孤儿记录。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteClass(Long id) {
        getRequiredClassForUpdate(id);
        long scheduleCount = classMapper.countClassSchedules(id);
        long dutyCount = classMapper.countClassDuties(id);
        if (scheduleCount > 0 || dutyCount > 0) {
            throw BusinessException.of(CommonCode.CLASS_IN_USE,
                    "班级已有课表或值班记录，请先清理关联数据");
        }
        if (classMapper.deleteClass(id) != 1) {
            throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "删除班级失败");
        }
    }

    /** 一次返回班级表单、筛选和值班/阶段分配需要的下拉数据。 */
    @Override
    public ClassOptionsVo getOptions() {
        return new ClassOptionsVo(
                classMapper.selectCampusOptions(),
                classMapper.selectCourseOptions(),
                classMapper.selectUserOptionsByRole(HEAD_TEACHER_ROLE),
                classMapper.selectUserOptionsByRole(TEACHER_ROLE));
    }

    /** 讲师列表来源于已生成课表中的实际阶段分配。 */
    @Override
    public List<ClassLecturerVo> listLecturers(Long classId) {
        getRequiredClass(classId);
        return classMapper.selectClassLecturers(classId);
    }

    /** 查询当前班级自己的值班数据，不包含 class_id 为空的校区统一值班。 */
    @Override
    public List<ClassDutyVo> listDuties(Long classId, LocalDate dateFrom, LocalDate dateTo) {
        getRequiredClass(classId);
        validateDateRange(dateFrom, dateTo);
        return classMapper.selectClassDuties(classId, dateFrom, dateTo)
                .stream().map(this::toDutyVo).toList();
    }

    /** 新增值班；类型决定固定时间，并检查课表匹配、重复和讲师时间冲突。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDuty(Long classId, ClassDutySaveReq req) {
        ClassEntity clazz = getRequiredClassForUpdate(classId);
        ClassDutyEntity duty = buildAndValidateDuty(clazz, null, req);
        if (classMapper.insertClassDuty(duty) != 1) {
            throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "新增班级值班失败");
        }
        return duty.getId();
    }

    /** 完整修改一条属于当前班级的值班记录。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDuty(Long classId, Long dutyId, ClassDutySaveReq req) {
        ClassEntity clazz = getRequiredClassForUpdate(classId);
        getRequiredDuty(classId, dutyId);
        ClassDutyEntity duty = buildAndValidateDuty(clazz, dutyId, req);
        duty.setId(dutyId);
        if (classMapper.updateClassDuty(duty) != 1) {
            throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "修改班级值班失败");
        }
    }

    /** 删除值班前限定其必须属于当前班级，避免跨班误删。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDuty(Long classId, Long dutyId) {
        getRequiredClassForUpdate(classId);
        getRequiredDuty(classId, dutyId);
        if (classMapper.deleteClassDuty(dutyId) != 1) {
            throw BusinessException.of(CommonCode.CLASS_OPERATION_FAILED, "删除班级值班失败");
        }
    }

    /** 查询实际课表快照。课程大纲后续调整不会悄悄改写已生成课表。 */
    @Override
    public List<ClassScheduleVo> listSchedules(Long classId) {
        getRequiredClass(classId);
        return classMapper.selectClassSchedules(classId).stream().map(this::toScheduleVo).toList();
    }

    /** 查询某一天的实际课表详情。 */
    @Override
    public ClassScheduleVo getSchedule(Long classId, LocalDate scheduleDate) {
        getRequiredClass(classId);
        return classMapper.selectClassSchedules(classId).stream()
                .filter(item -> scheduleDate.equals(item.getScheduleDate()))
                .findFirst().map(this::toScheduleVo)
                .orElseThrow(() -> BusinessException.of(CommonCode.CLASS_SCHEDULE_DATE_NOT_FOUND));
    }

    /**
     * 插入临时课程，并把所选日期原有课程及后续课程整体顺延。
     * 数据库一天只允许一条日程，因此临时课会占用所选日期，而不是写入同日第二行。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassScheduleSummaryVo addTemporaryLesson(Long classId, LocalDate scheduleDate,
                                                      TemporaryLessonReq req) {
        getRequiredClassForUpdate(classId);
        List<ClassScheduleEntity> currentRows = classMapper.selectClassSchedules(classId);
        if (currentRows.stream().noneMatch(item -> scheduleDate.equals(item.getScheduleDate()))) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_DATE_NOT_FOUND);
        }
        if (classMapper.countClassDutiesFromDate(classId, scheduleDate) > 0) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_HAS_DUTIES,
                    "加课日期及之后已有值班，请先调整值班安排");
        }
        ClassScheduleRule rule = loadAndValidateRule();
        validateMutableScheduleDate(scheduleDate, rule);
        Set<LocalDate> holidays = parseHolidayDates(rule.getHolidayDates());
        validateActiveRole(req.getTeacherId(), TEACHER_ROLE,
                CommonCode.CLASS_TEACHER_INVALID, "所选讲师不存在、已停用或没有讲师角色");

        List<ClassScheduleEntity> courseQueue = currentRows.stream()
                .filter(item -> !item.getScheduleDate().isBefore(scheduleDate))
                .filter(item -> TYPE_CLASS.equals(item.getClassType()))
                .map(this::copyClassPayload).toList();
        Map<LocalDate, ClassScheduleEntity> existingByDate = new HashMap<>();
        currentRows.stream().filter(item -> !item.getScheduleDate().isBefore(scheduleDate))
                .forEach(item -> existingByDate.put(item.getScheduleDate(), item));
        List<ClassScheduleEntity> rebuilt = new ArrayList<>();
        ClassScheduleEntity temporary = new ClassScheduleEntity();
        temporary.setClassId(classId); temporary.setScheduleDate(scheduleDate);
        temporary.setClassType(TYPE_CLASS); temporary.setCourseDetailId(null);
        temporary.setCourseContent(req.getCourseContent().trim()); temporary.setTeacherId(req.getTeacherId());
        rebuilt.add(temporary);

        int courseIndex = 0;
        int scannedDays = 0;
        LocalDate cursor = scheduleDate.plusDays(1);
        while (courseIndex < courseQueue.size()) {
            if (++scannedDays > MAX_GENERATION_DAYS) {
                throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                        "临时加课后无法在合理日期范围内完成重排");
            }
            String dayType = resolveRebuildScheduleType(cursor, existingByDate, rule, holidays);
            ClassScheduleEntity row = new ClassScheduleEntity();
            row.setClassId(classId); row.setScheduleDate(cursor); row.setClassType(dayType);
            if (TYPE_CLASS.equals(dayType)) {
                ClassScheduleEntity payload = courseQueue.get(courseIndex++);
                row.setCourseDetailId(payload.getCourseDetailId());
                row.setCourseContent(payload.getCourseContent()); row.setTeacherId(payload.getTeacherId());
            } else {
                row.setCourseContent(nonClassContent(dayType));
            }
            rebuilt.add(row); cursor = cursor.plusDays(1);
        }

        for (ClassScheduleEntity row : rebuilt) {
            if (TYPE_CLASS.equals(row.getClassType()) && row.getTeacherId() != null
                    && classMapper.countScheduleTeacherConflict(classId, row.getTeacherId(), row.getScheduleDate()) > 0) {
                throw BusinessException.of(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT,
                        "讲师在 " + row.getScheduleDate() + " 已被其它班级占用");
            }
        }
        classMapper.deleteClassSchedulesFromDate(classId, scheduleDate);
        if (classMapper.insertClassSchedules(rebuilt) != rebuilt.size()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_OPERATION_FAILED, "临时加课后的课表写入不完整");
        }
        return nonNullSummary(classMapper.selectScheduleSummary(classId));
    }

    /**
     * 按全局排课规则生成班级课表。只有 CLASS 日消耗一个课程详情，
     * 自习、休息和配置节假日会形成日程但不消耗课程进度。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassScheduleSummaryVo generateSchedules(Long classId, ClassScheduleGenerateReq req) {
        ClassEntity clazz = getRequiredClassForUpdate(classId);
        CourseEntity course = getRequiredCourse(clazz.getCourseId());
        if (!OFFLINE.equals(course.getTeachingMode())) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_DETAIL_MISSING,
                    "只有线下课程可以生成按日班级课表");
        }
        List<CourseDetailEntity> details = courseMapper.selectCourseDetails(course.getId(), OFFLINE);
        if (details.isEmpty()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_DETAIL_MISSING);
        }
        validateContinuousDetails(details);

        long existing = classMapper.countClassSchedules(classId);
        if (existing > 0 && !Boolean.TRUE.equals(req.getOverwrite())) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_EXISTS);
        }
        if (existing > 0 && classMapper.countClassDuties(classId) > 0) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_HAS_DUTIES);
        }

        ClassScheduleRule rule = loadAndValidateRule();
        Set<LocalDate> holidays = parseHolidayDates(rule.getHolidayDates());
        int firstWeekday = req.getFirstClassDate().getDayOfWeek().getValue();
        if (!rule.getClassDays().contains(firstWeekday)
                || Boolean.TRUE.equals(rule.getHolidayRest()) && holidays.contains(req.getFirstClassDate())) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_FIRST_DATE_INVALID);
        }

        List<ClassScheduleEntity> schedules = generateScheduleRows(
                classId, req.getFirstClassDate(), details, rule, holidays);
        if (existing > 0) classMapper.deleteClassSchedules(classId);
        if (classMapper.insertClassSchedules(schedules) != schedules.size()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_OPERATION_FAILED, "课表写入不完整");
        }
        return nonNullSummary(classMapper.selectScheduleSummary(classId));
    }

    /**
     * 修改某一天的课表类型，并从该日开始重新排列后续课程。
     *
     * <p>非上课日改成上课日时，下一节及之后的课程整体前移；上课日改成
     * 自习、休息或节假日时，当前课程及之后内容整体后移。课程详情、阶段和
     * 已分配讲师作为一个整体移动，不会发生课程内容与讲师错位。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClassScheduleSummaryVo adjustSchedule(Long classId, LocalDate scheduleDate,
                                                  ClassScheduleAdjustReq req) {
        getRequiredClassForUpdate(classId);
        List<ClassScheduleEntity> currentRows = classMapper.selectClassSchedules(classId);
        if (currentRows.isEmpty()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_DATE_NOT_FOUND,
                    "班级尚未生成课表");
        }
        ClassScheduleEntity target = currentRows.stream()
                .filter(item -> scheduleDate.equals(item.getScheduleDate()))
                .findFirst()
                .orElseThrow(() -> BusinessException.of(CommonCode.CLASS_SCHEDULE_DATE_NOT_FOUND));
        String requestedType = req.getClassType().trim().toUpperCase();
        if (requestedType.equals(target.getClassType())) {
            return nonNullSummary(classMapper.selectScheduleSummary(classId));
        }
        ClassScheduleRule rule = loadAndValidateRule();
        validateMutableScheduleDate(scheduleDate, rule);
        Set<LocalDate> holidays = parseHolidayDates(rule.getHolidayDates());
        if (classMapper.countClassDutiesFromDate(classId, scheduleDate) > 0) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_HAS_DUTIES);
        }

        // 课程队列只提取 CLASS 行；课程详情、内容和讲师会一起移动到新的上课日期。
        List<ClassScheduleEntity> courseQueue = currentRows.stream()
                .filter(item -> !item.getScheduleDate().isBefore(scheduleDate))
                .filter(item -> TYPE_CLASS.equals(item.getClassType()))
                .map(this::copyClassPayload)
                .toList();
        if (courseQueue.isEmpty()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID,
                    "调整日期之后没有可重排的课程内容");
        }

        Map<LocalDate, ClassScheduleEntity> existingByDate = new HashMap<>();
        currentRows.stream()
                .filter(item -> !item.getScheduleDate().isBefore(scheduleDate))
                .forEach(item -> existingByDate.put(item.getScheduleDate(), item));
        List<ClassScheduleEntity> rebuilt = new ArrayList<>();
        LocalDate cursor = scheduleDate;
        int courseIndex = 0;
        int scannedDays = 0;
        while (courseIndex < courseQueue.size()) {
            if (++scannedDays > MAX_GENERATION_DAYS) {
                throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                        "动态调整无法在合理日期范围内完成");
            }
            String dayType;
            if (cursor.equals(scheduleDate)) {
                dayType = requestedType;
            } else {
                dayType = resolveRebuildScheduleType(cursor, existingByDate, rule, holidays);
            }

            ClassScheduleEntity row = new ClassScheduleEntity();
            row.setClassId(classId);
            row.setScheduleDate(cursor);
            row.setClassType(dayType);
            if (TYPE_CLASS.equals(dayType)) {
                ClassScheduleEntity payload = courseQueue.get(courseIndex++);
                row.setCourseDetailId(payload.getCourseDetailId());
                row.setCourseContent(payload.getCourseContent());
                row.setTeacherId(payload.getTeacherId());
            } else {
                row.setCourseContent(nonClassContent(dayType));
            }
            rebuilt.add(row);
            cursor = cursor.plusDays(1);
        }

        // 课程移动后讲师日期也会变化，写入前必须重新校验跨班占用。
        for (ClassScheduleEntity row : rebuilt) {
            if (TYPE_CLASS.equals(row.getClassType()) && row.getTeacherId() != null
                    && classMapper.countScheduleTeacherConflict(classId,
                    row.getTeacherId(), row.getScheduleDate()) > 0) {
                throw BusinessException.of(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT,
                        "动态调整后讲师在 " + row.getScheduleDate() + " 已被其它班级占用");
            }
        }

        classMapper.deleteClassSchedulesFromDate(classId, scheduleDate);
        if (classMapper.insertClassSchedules(rebuilt) != rebuilt.size()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_OPERATION_FAILED,
                    "动态调整后的课表写入不完整");
        }
        return nonNullSummary(classMapper.selectScheduleSummary(classId));
    }
    /** 清空课表会影响阶段讲师分配，因此存在值班时不允许执行。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSchedules(Long classId) {
        getRequiredClassForUpdate(classId);
        if (classMapper.countClassDuties(classId) > 0) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_HAS_DUTIES,
                    "班级已有值班记录，请先删除值班再清空课表");
        }
        classMapper.deleteClassSchedules(classId);
    }

    /** 按课程阶段汇总日期范围、课时数和当前讲师分配。 */
    @Override
    public List<ClassStageVo> listStages(Long classId) {
        getRequiredClass(classId);
        return classMapper.selectClassStages(classId);
    }

    /**
     * 一次保存全部课程阶段讲师。
     * 先完成所有阶段、讲师和日期冲突校验，再执行更新，避免出现只保存一半的状态。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignStageTeachers(Long classId, ClassStageTeacherBatchReq req) {
        getRequiredClassForUpdate(classId);
        Set<String> stageNames = new HashSet<>();

        // 第一轮只做完整性与角色校验，任何一条失败时数据库尚未发生更新。
        for (ClassStageTeacherAssignmentReq assignment : req.getAssignments()) {
            String stageName = normalizeOptional(assignment.getStageName());
            if (stageName == null || !stageNames.add(stageName)) {
                throw BusinessException.of(CommonCode.PARAM_ERROR, "课程阶段为空或重复");
            }
            assignment.setStageName(stageName);
            if (classMapper.countClassStage(classId, stageName) == 0) {
                throw BusinessException.of(CommonCode.CLASS_STAGE_NOT_FOUND,
                        "课程阶段不存在：" + stageName);
            }
            validateActiveRole(assignment.getTeacherId(), TEACHER_ROLE,
                    CommonCode.CLASS_TEACHER_INVALID,
                    "阶段“" + stageName + "”选择的讲师不存在、已停用或没有讲师角色");
        }

        // 第二轮统一检查跨班占用，保证冲突发生时不会留下部分成功的数据。
        for (ClassStageTeacherAssignmentReq assignment : req.getAssignments()) {
            if (classMapper.countStageTeacherConflict(classId, assignment.getStageName(),
                    assignment.getTeacherId()) > 0) {
                throw BusinessException.of(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT,
                        "阶段“" + assignment.getStageName() + "”的讲师在相同日期已被其它班级占用");
            }
        }

        // 所有校验通过后才逐阶段写入；事务保证任意更新异常时整体回滚。
        for (ClassStageTeacherAssignmentReq assignment : req.getAssignments()) {
            if (classMapper.assignStageTeacher(classId, assignment.getStageName(),
                    assignment.getTeacherId()) == 0) {
                throw BusinessException.of(CommonCode.CLASS_SCHEDULE_OPERATION_FAILED,
                        "阶段“" + assignment.getStageName() + "”讲师分配失败");
            }
        }
    }

    /** 为一个阶段统一分配讲师；同一天已在其它班上课时拒绝分配。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignStageTeacher(Long classId, String stageName, ClassStageTeacherReq req) {
        getRequiredClassForUpdate(classId);
        String normalizedStage = normalizeOptional(stageName);
        if (normalizedStage == null || classMapper.countClassStage(classId, normalizedStage) == 0) {
            throw BusinessException.of(CommonCode.CLASS_STAGE_NOT_FOUND);
        }
        validateActiveRole(req.getTeacherId(), TEACHER_ROLE,
                CommonCode.CLASS_TEACHER_INVALID, "所选讲师不存在、已停用或没有讲师角色");
        if (classMapper.countStageTeacherConflict(classId, normalizedStage, req.getTeacherId()) > 0) {
            throw BusinessException.of(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT);
        }
        if (classMapper.assignStageTeacher(classId, normalizedStage, req.getTeacherId()) == 0) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_OPERATION_FAILED, "阶段讲师分配失败");
        }
    }

    /**
     * 给一个确定的上课日期分配讲师。
     * 只允许修改 CLASS 日程，并复用阶段分配相同的讲师角色和同日跨班冲突校验。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignScheduleTeacher(Long classId, LocalDate scheduleDate,
                                      ClassScheduleTeacherReq req) {
        getRequiredClassForUpdate(classId);
        ClassScheduleEntity schedule = classMapper.selectClassSchedules(classId).stream()
                .filter(item -> scheduleDate.equals(item.getScheduleDate()))
                .findFirst()
                .orElseThrow(() -> BusinessException.of(CommonCode.CLASS_SCHEDULE_DATE_NOT_FOUND));
        if (!TYPE_CLASS.equals(schedule.getClassType())) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID,
                    "只有上课日程可以分配讲师");
        }
        validateActiveRole(req.getTeacherId(), TEACHER_ROLE,
                CommonCode.CLASS_TEACHER_INVALID, "所选讲师不存在、已停用或没有讲师角色");
        if (classMapper.countScheduleTeacherConflict(classId, req.getTeacherId(), scheduleDate) > 0) {
            throw BusinessException.of(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT);
        }
        if (classMapper.assignScheduleTeacher(classId, scheduleDate, req.getTeacherId()) == 0) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_OPERATION_FAILED,
                    "该日课程讲师分配失败");
        }
    }

    private ClassDutyEntity buildAndValidateDuty(ClassEntity clazz, Long excludeId, ClassDutySaveReq req) {
        validateActiveRole(req.getTeacherId(), TEACHER_ROLE,
                CommonCode.CLASS_TEACHER_INVALID, "所选值班讲师不存在、已停用或没有讲师角色");
        String dutyType = req.getDutyType().trim().toUpperCase();
        String startTime;
        String endTime;
        if (DUTY_EVENING_CLASS.equals(dutyType)) {
            startTime = "19:00";
            endTime = "21:00";
        } else if (DUTY_SELF_STUDY.equals(dutyType)) {
            startTime = "09:00";
            endTime = "18:00";
            String scheduleType = classMapper.selectScheduleType(clazz.getId(), req.getDutyDate());
            if (!TYPE_SELF_STUDY.equals(scheduleType)) {
                throw BusinessException.of(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH,
                        "自习日值班只能安排在课表类型为自习的日期");
            }
        } else {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "不支持的班级值班类型");
        }
        if (classMapper.countDuplicateDuty(clazz.getId(), req.getDutyDate(), dutyType, excludeId) > 0) {
            throw BusinessException.of(CommonCode.CLASS_DUTY_DUPLICATE);
        }
        if (classMapper.countDutyTeacherConflict(req.getTeacherId(), req.getDutyDate(),
                startTime, endTime, excludeId) > 0) {
            throw BusinessException.of(CommonCode.CLASS_DUTY_TEACHER_CONFLICT);
        }
        ClassDutyEntity duty = new ClassDutyEntity();
        duty.setClassId(clazz.getId());
        duty.setCampusId(clazz.getCampusId());
        duty.setTeacherId(req.getTeacherId());
        duty.setDutyDate(req.getDutyDate());
        duty.setDutyType(dutyType);
        duty.setStartTime(startTime);
        duty.setEndTime(endTime);
        duty.setRemark(normalizeOptional(req.getRemark()));
        return duty;
    }

    /** 复制一节课的业务载荷；日期和数据库主键由动态重排重新生成。 */
    private ClassScheduleEntity copyClassPayload(ClassScheduleEntity source) {
        ClassScheduleEntity target = new ClassScheduleEntity();
        target.setCourseDetailId(source.getCourseDetailId());
        target.setCourseContent(source.getCourseContent());
        target.setTeacherId(source.getTeacherId());
        return target;
    }

    /** 根据全局规则计算一个新增日期的默认类型。 */
    private String resolveDefaultScheduleType(LocalDate date, ClassScheduleRule rule,
                                              Set<LocalDate> holidays) {
        if (Boolean.TRUE.equals(rule.getHolidayRest()) && holidays.contains(date)) {
            return TYPE_HOLIDAY;
        }
        int weekday = date.getDayOfWeek().getValue();
        if (rule.getClassDays().contains(weekday)) return TYPE_CLASS;
        if (rule.getSelfStudyDays().contains(weekday)) return TYPE_SELF_STUDY;
        return TYPE_REST;
    }

    /**
     * 校验某一天是否允许人工调整。
     * 自习日和固定休息日属于整期硬规则，不能改成上课，也不能插入临时课程。
     */
    private void validateMutableScheduleDate(LocalDate date, ClassScheduleRule rule) {
        int weekday = date.getDayOfWeek().getValue();
        if (rule.getSelfStudyDays().contains(weekday)) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID,
                    "周四为固定自习日，整期课表不可调整");
        }
        if (rule.getRestDays().contains(weekday)) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID,
                    "周日为固定休息日，整期课表不可调整");
        }
    }

    /**
     * 重排时固定自习日和固定休息日优先级最高；其它日期保留已经人工调整过的类型。
     * 这样旧数据中即使存在错误的周四/周日类型，也会在下一次重排时自动恢复。
     */
    private String resolveRebuildScheduleType(LocalDate date,
                                              Map<LocalDate, ClassScheduleEntity> existingByDate,
                                              ClassScheduleRule rule,
                                              Set<LocalDate> holidays) {
        int weekday = date.getDayOfWeek().getValue();
        if (rule.getSelfStudyDays().contains(weekday)) return TYPE_SELF_STUDY;
        if (rule.getRestDays().contains(weekday)) return TYPE_REST;
        ClassScheduleEntity existing = existingByDate.get(date);
        return existing == null
                ? resolveDefaultScheduleType(date, rule, holidays)
                : existing.getClassType();
    }

    /** 返回非上课日的统一展示内容。 */
    private String nonClassContent(String classType) {
        return switch (classType) {
            case TYPE_SELF_STUDY -> "自习";
            case TYPE_HOLIDAY -> "法定节假日";
            case TYPE_REST -> "休息";
            default -> throw BusinessException.of(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID,
                    "不支持的课表类型：" + classType);
        };
    }
    private List<ClassScheduleEntity> generateScheduleRows(Long classId, LocalDate firstDate,
                                                            List<CourseDetailEntity> details,
                                                            ClassScheduleRule rule,
                                                            Set<LocalDate> holidays) {
        List<ClassScheduleEntity> rows = new ArrayList<>();
        LocalDate cursor = firstDate;
        int detailIndex = 0;
        int scannedDays = 0;
        while (detailIndex < details.size()) {
            if (++scannedDays > MAX_GENERATION_DAYS) {
                throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                        "排课规则无法在合理范围内完成课程，请检查上课日配置");
            }
            ClassScheduleEntity row = new ClassScheduleEntity();
            row.setClassId(classId);
            row.setScheduleDate(cursor);
            int weekday = cursor.getDayOfWeek().getValue();
            if (Boolean.TRUE.equals(rule.getHolidayRest()) && holidays.contains(cursor)) {
                row.setClassType(TYPE_HOLIDAY);
                row.setCourseContent("法定节假日");
            } else if (rule.getClassDays().contains(weekday)) {
                CourseDetailEntity detail = details.get(detailIndex++);
                row.setClassType(TYPE_CLASS);
                row.setCourseDetailId(detail.getId());
                row.setCourseContent(detail.getClassContent());
            } else if (rule.getSelfStudyDays().contains(weekday)) {
                row.setClassType(TYPE_SELF_STUDY);
                row.setCourseContent("自习");
            } else {
                row.setClassType(TYPE_REST);
                row.setCourseContent("休息");
            }
            rows.add(row);
            cursor = cursor.plusDays(1);
        }
        return rows;
    }

    private ClassScheduleRule loadAndValidateRule() {
        String json = classMapper.selectConfigValue(RULE_KEY);
        if (!StringUtils.hasText(json)) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID, "未配置排课规则");
        }
        final ClassScheduleRule rule;
        try {
            rule = JSON.parseObject(json, ClassScheduleRule.class);
        } catch (RuntimeException ex) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID, "排课规则 JSON 格式错误");
        }
        if (rule == null || rule.getClassDays() == null || rule.getClassDays().isEmpty()) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID, "上课日不能为空");
        }
        if (rule.getSelfStudyDays() == null) rule.setSelfStudyDays(new ArrayList<>());
        if (rule.getRestDays() == null) rule.setRestDays(new ArrayList<>());
        validateWeekdays(rule.getClassDays());
        validateWeekdays(rule.getSelfStudyDays());
        validateWeekdays(rule.getRestDays());
        Set<Integer> covered = new HashSet<>();
        for (Integer day : rule.getClassDays()) if (!covered.add(day)) invalidRuleOverlap();
        for (Integer day : rule.getSelfStudyDays()) if (!covered.add(day)) invalidRuleOverlap();
        for (Integer day : rule.getRestDays()) if (!covered.add(day)) invalidRuleOverlap();
        if (covered.size() != 7) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                    "上课日、自习日和休息日必须完整覆盖周一到周日");
        }
        return rule;
    }

    private void validateWeekdays(List<Integer> days) {
        for (Integer day : days) {
            if (day == null || day < 1 || day > 7) {
                throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                        "星期配置只能使用 1 到 7");
            }
        }
    }

    private void invalidRuleOverlap() {
        throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                "同一个星期不能同时配置为上课、自习或休息");
    }

    private Set<LocalDate> parseHolidayDates(List<String> configuredDates) {
        if (configuredDates == null || configuredDates.isEmpty()) return Collections.emptySet();
        Set<LocalDate> result = new HashSet<>();
        try {
            for (String value : configuredDates) result.add(LocalDate.parse(value));
        } catch (DateTimeParseException | NullPointerException ex) {
            throw BusinessException.of(CommonCode.CLASS_SCHEDULE_CONFIG_INVALID,
                    "holidayDates 必须使用 yyyy-MM-dd 格式");
        }
        return result;
    }

    private void validateContinuousDetails(List<CourseDetailEntity> details) {
        for (int index = 0; index < details.size(); index++) {
            CourseDetailEntity detail = details.get(index);
            if (detail.getDayNumber() == null || detail.getDayNumber() != index + 1
                    || !StringUtils.hasText(detail.getClassContent())) {
                throw BusinessException.of(CommonCode.CLASS_SCHEDULE_DETAIL_MISSING,
                        "课程详情必须从第 1 天连续排列且上课内容完整");
            }
        }
    }

    private void validateRelations(Long campusId, Long courseId, Long headTeacherId) {
        if (classMapper.countCampus(campusId) == 0) {
            throw BusinessException.of(CommonCode.CLASS_RELATION_INVALID, "所选校区不存在");
        }
        getRequiredCourse(courseId);
        validateActiveRole(headTeacherId, HEAD_TEACHER_ROLE,
                CommonCode.CLASS_RELATION_INVALID, "所选班主任不存在、已停用或没有班主任角色");
    }

    private void validateActiveRole(Long userId, String roleCode, CommonCode code, String message) {
        if (classMapper.countActiveUserRole(userId, roleCode) == 0) {
            throw BusinessException.of(code, message);
        }
    }

    private void validateDateRange(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "开始日期不能晚于结束日期");
        }
    }

    private ClassEntity getRequiredClass(Long id) {
        ClassEntity entity = classMapper.selectClassById(id);
        if (entity == null) throw BusinessException.of(CommonCode.CLASS_NOT_FOUND);
        return entity;
    }

    private ClassEntity getRequiredClassForUpdate(Long id) {
        ClassEntity entity = classMapper.selectClassByIdForUpdate(id);
        if (entity == null) throw BusinessException.of(CommonCode.CLASS_NOT_FOUND);
        return entity;
    }

    private CourseEntity getRequiredCourse(Long id) {
        CourseEntity entity = courseMapper.selectCourseById(id);
        if (entity == null) throw BusinessException.of(CommonCode.CLASS_RELATION_INVALID, "所选课程不存在");
        return entity;
    }

    private ClassDutyEntity getRequiredDuty(Long classId, Long dutyId) {
        ClassDutyEntity entity = classMapper.selectClassDuty(classId, dutyId);
        if (entity == null) throw BusinessException.of(CommonCode.CLASS_DUTY_NOT_FOUND);
        return entity;
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private ClassScheduleSummaryVo nonNullSummary(ClassScheduleSummaryVo summary) {
        if (summary != null) return summary;
        ClassScheduleSummaryVo empty = new ClassScheduleSummaryVo();
        empty.setTotalCount(0L);
        empty.setClassCount(0L);
        empty.setSelfStudyCount(0L);
        empty.setRestCount(0L);
        empty.setHolidayCount(0L);
        empty.setAssignedCount(0L);
        return empty;
    }

    private ClassVo toClassVo(ClassEntity source) {
        ClassVo target = new ClassVo();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    private ClassDutyVo toDutyVo(ClassDutyEntity source) {
        ClassDutyVo target = new ClassDutyVo();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    private ClassScheduleVo toScheduleVo(ClassScheduleEntity source) {
        ClassScheduleVo target = new ClassScheduleVo();
        BeanUtils.copyProperties(source, target);
        return target;
    }
}
