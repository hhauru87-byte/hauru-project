package com.lzh.models.campus.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CourseCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailPositionReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailUpdateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseUpdateReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseClassVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseDetailVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseScheduleExportRow;
import com.lzh.models.campus.pojo.vo.resvo.CourseTeacherVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseVo;
import com.lzh.models.campus.service.CourseScheduleExcelExporter;
import com.lzh.models.campus.service.CourseService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 课程业务实现。
 *
 * <p>课程详情的插入、移动和删除都在事务内重排 day_number，确保线下课程始终保持
 * 1、2、3……的连续顺序。</p>
 */
@Service
public class CourseServiceImpl implements CourseService {

    private static final String ONLINE = "ONLINE";
    private static final String OFFLINE = "OFFLINE";
    /** 移动详情时临时使用不会与合法天数冲突的哨兵值。 */
    private static final int MOVING_SENTINEL = -1;

    private final CourseMapper courseMapper;
    private final CourseScheduleExcelExporter excelExporter;

    public CourseServiceImpl(CourseMapper courseMapper, CourseScheduleExcelExporter excelExporter) {
        this.courseMapper = courseMapper;
        this.excelExporter = excelExporter;
    }

    /** 分页查询课程并规范化可选筛选条件。 */
    @Override
    public PageResult<CourseVo> queryCourses(CourseQueryReq query) {
        query.setKeyword(normalizeOptional(query.getKeyword()));
        query.setTeachingMode(normalizeOptional(query.getTeachingMode()));
        long total = courseMapper.countCourses(query);
        if (total == 0) {
            return new PageResult<>(query.getPageNum(), query.getPageSize(), 0L, List.of());
        }
        List<CourseVo> list = courseMapper.selectCourses(query, query.getOffset(), query.getPageSize())
                .stream().map(this::toCourseVo).toList();
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, list);
    }

    /** 查询课程详情，不存在时返回课程业务错误。 */
    @Override
    public CourseVo getCourse(Long id) {
        return toCourseVo(getRequiredCourse(id));
    }

    /** 新增课程前检查标准化后的名称唯一性。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCourse(CourseCreateReq req) {
        String courseName = req.getCourseName().trim();
        if (courseMapper.countCourseName(courseName, null) > 0) {
            throw BusinessException.of(CommonCode.COURSE_NAME_EXISTS);
        }
        CourseEntity course = new CourseEntity();
        course.setCourseName(courseName);
        course.setCourseDays(req.getCourseDays());
        course.setTeachingMode(req.getTeachingMode().trim().toUpperCase());
        course.setMaterialPath(req.getMaterialPath().trim());
        if (courseMapper.insertCourse(course) != 1) {
            throw BusinessException.of(CommonCode.COURSE_OPERATION_FAILED, "新增课程失败");
        }
        return course.getId();
    }

    /** 修改课程；已有详情时禁止切换线上/线下模式，避免详情字段语义失效。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCourse(Long id, CourseUpdateReq req) {
        CourseEntity current = getRequiredCourse(id);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的课程字段");
        }
        validateRequiredText(req.getCourseName(), "课程名称不能为空");
        validateRequiredText(req.getTeachingMode(), "上课方式不能为空");
        validateRequiredText(req.getMaterialPath(), "资料路径不能为空");

        String courseName = trimNullable(req.getCourseName());
        if (courseName != null && courseMapper.countCourseName(courseName, id) > 0) {
            throw BusinessException.of(CommonCode.COURSE_NAME_EXISTS);
        }
        String teachingMode = req.getTeachingMode() == null ? null : req.getTeachingMode().trim().toUpperCase();
        if (teachingMode != null && !teachingMode.equals(current.getTeachingMode())
                && courseMapper.countCourseDetails(id) > 0) {
            throw BusinessException.of(CommonCode.COURSE_MODE_CHANGE_FORBIDDEN);
        }

        CourseEntity update = new CourseEntity();
        update.setId(id);
        update.setCourseName(courseName);
        update.setCourseDays(req.getCourseDays());
        update.setTeachingMode(teachingMode);
        update.setMaterialPath(trimNullable(req.getMaterialPath()));
        if (courseMapper.updateCourse(update) != 1) {
            throw BusinessException.of(CommonCode.COURSE_OPERATION_FAILED, "修改课程失败");
        }
    }

    /** 有班级或实际排课引用时拒绝删除；未使用课程连同详情一起删除。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCourse(Long id) {
        getRequiredCourse(id);
        if (courseMapper.countCourseReferences(id) > 0) {
            throw BusinessException.of(CommonCode.COURSE_IN_USE,
                    "课程已被班级或实际课表使用，不能删除");
        }
        courseMapper.deleteCourseDetails(id);
        if (courseMapper.deleteCourse(id) != 1) {
            throw BusinessException.of(CommonCode.COURSE_OPERATION_FAILED, "删除课程失败");
        }
    }

    /** 返回按课程模式排序后的全部详情。 */
    @Override
    public List<CourseDetailVo> listCourseDetails(Long courseId) {
        CourseEntity course = getRequiredCourse(courseId);
        return courseMapper.selectCourseDetails(courseId, course.getTeachingMode())
                .stream().map(this::toDetailVo).toList();
    }

    /** 查询必须属于指定课程的详情。 */
    @Override
    public CourseDetailVo getCourseDetail(Long courseId, Long detailId) {
        getRequiredCourse(courseId);
        return toDetailVo(getRequiredDetail(courseId, detailId));
    }

    /**
     * 新增详情。线下课程允许插入到任意合法位置；线上课程只保存阶段名。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCourseDetail(Long courseId, CourseDetailCreateReq req) {
        CourseEntity course = getRequiredCourseForUpdate(courseId);
        CourseDetailEntity detail = new CourseDetailEntity();
        detail.setCourseId(courseId);
        detail.setStageName(req.getStageName().trim());

        if (OFFLINE.equals(course.getTeachingMode())) {
            if (!StringUtils.hasText(req.getClassContent())) {
                throw BusinessException.of(CommonCode.PARAM_ERROR, "线下课程的上课内容不能为空");
            }
            int count = courseMapper.countCourseDetails(courseId);
            int position = req.getDayNumber() == null ? count + 1 : req.getDayNumber();
            validateInsertPosition(position, count);
            courseMapper.increaseDayNumbersFrom(courseId, position);
            detail.setDayNumber(position);
            detail.setClassContent(req.getClassContent().trim());
        } else {
            detail.setDayNumber(null);
            detail.setClassContent(null);
        }

        if (courseMapper.insertCourseDetail(detail) != 1) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_OPERATION_FAILED, "新增课程详情失败");
        }
        return detail.getId();
    }

    /** 修改详情文本；若线下课程同时传入 dayNumber，则复用统一移动算法。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCourseDetail(Long courseId, Long detailId, CourseDetailUpdateReq req) {
        CourseEntity course = getRequiredCourseForUpdate(courseId);
        CourseDetailEntity current = getRequiredDetail(courseId, detailId);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的课程详情字段");
        }
        validateRequiredText(req.getStageName(), "课程阶段不能为空");

        if (OFFLINE.equals(course.getTeachingMode())
                && req.getClassContent() != null && !StringUtils.hasText(req.getClassContent())) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "线下课程的上课内容不能为空");
        }
        if (OFFLINE.equals(course.getTeachingMode()) && req.getDayNumber() != null
                && !req.getDayNumber().equals(current.getDayNumber())) {
            moveOfflineDetail(courseId, current, req.getDayNumber());
        }

        CourseDetailEntity update = new CourseDetailEntity();
        update.setId(detailId);
        update.setStageName(trimNullable(req.getStageName()));
        update.setClassContent(OFFLINE.equals(course.getTeachingMode())
                ? trimNullable(req.getClassContent()) : null);
        if (courseMapper.updateCourseDetailFields(update, ONLINE.equals(course.getTeachingMode())) != 1) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_OPERATION_FAILED, "修改课程详情失败");
        }
    }

    /** 独立调整详情位置，便于前端实现上移、下移和直接输入目标天数。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void moveCourseDetail(Long courseId, Long detailId, CourseDetailPositionReq req) {
        CourseEntity course = getRequiredCourseForUpdate(courseId);
        if (ONLINE.equals(course.getTeachingMode())) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_POSITION_INVALID,
                    "线上课程详情不使用第几天排序");
        }
        CourseDetailEntity current = getRequiredDetail(courseId, detailId);
        if (!req.getDayNumber().equals(current.getDayNumber())) {
            moveOfflineDetail(courseId, current, req.getDayNumber());
        }
    }

    /** 删除详情前检查实际课表引用，删除后自动补齐线下课程天数。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCourseDetail(Long courseId, Long detailId) {
        CourseEntity course = getRequiredCourseForUpdate(courseId);
        CourseDetailEntity detail = getRequiredDetail(courseId, detailId);
        if (courseMapper.countDetailScheduleReferences(detailId) > 0) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_IN_USE,
                    "课程详情已用于实际课表，不能删除");
        }
        if (courseMapper.deleteCourseDetail(detailId) != 1) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_OPERATION_FAILED, "删除课程详情失败");
        }
        if (OFFLINE.equals(course.getTeachingMode()) && detail.getDayNumber() != null) {
            courseMapper.decreaseDayNumbersAfter(courseId, detail.getDayNumber());
        }
    }

    /** 查询课程关联班级；班级和课程的关系以 sys_class.course_id 为准。 */
    @Override
    public List<CourseClassVo> listCourseClasses(Long courseId) {
        getRequiredCourse(courseId);
        return courseMapper.selectCourseClasses(courseId);
    }

    /** 查询实际授课讲师；结果来自已经分配 teacher_id 的班级课表。 */
    @Override
    public List<CourseTeacherVo> listCourseTeachers(Long courseId) {
        getRequiredCourse(courseId);
        return courseMapper.selectCourseTeachers(courseId);
    }

    /** 导出课程大纲、关联班级及实际课表。 */
    @Override
    public byte[] exportSchedule(Long courseId) {
        CourseVo course = getCourse(courseId);
        List<CourseDetailVo> details = listCourseDetails(courseId);
        List<CourseClassVo> classes = courseMapper.selectCourseClasses(courseId);
        List<CourseTeacherVo> teachers = courseMapper.selectCourseTeachers(courseId);
        List<CourseScheduleExportRow> rows = courseMapper.selectCourseScheduleRows(courseId);
        return excelExporter.export(course, details, classes, teachers, rows);
    }

    /** 使用临时哨兵释放原位置，再按前移或后移方向重排受影响区间。 */
    private void moveOfflineDetail(Long courseId, CourseDetailEntity current, int targetDay) {
        int count = courseMapper.countCourseDetails(courseId);
        if (targetDay < 1 || targetDay > count) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_POSITION_INVALID,
                    "目标天数必须在 1 到 " + count + " 之间");
        }
        int oldDay = current.getDayNumber();
        courseMapper.updateCourseDetailDay(current.getId(), MOVING_SENTINEL);
        if (targetDay < oldDay) {
            courseMapper.increaseDayNumbersBetween(courseId, targetDay, oldDay - 1);
        } else {
            courseMapper.decreaseDayNumbersBetween(courseId, oldDay + 1, targetDay);
        }
        if (courseMapper.updateCourseDetailDay(current.getId(), targetDay) != 1) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_OPERATION_FAILED, "调整课程顺序失败");
        }
    }

    /** 新增时合法位置范围为 1 到当前详情数量加 1。 */
    private void validateInsertPosition(int position, int count) {
        if (position < 1 || position > count + 1) {
            throw BusinessException.of(CommonCode.COURSE_DETAIL_POSITION_INVALID,
                    "插入天数必须在 1 到 " + (count + 1) + " 之间");
        }
    }

    private CourseEntity getRequiredCourse(Long id) {
        CourseEntity course = courseMapper.selectCourseById(id);
        if (course == null) throw BusinessException.of(CommonCode.COURSE_NOT_FOUND);
        return course;
    }

    private CourseEntity getRequiredCourseForUpdate(Long id) {
        CourseEntity course = courseMapper.selectCourseByIdForUpdate(id);
        if (course == null) throw BusinessException.of(CommonCode.COURSE_NOT_FOUND);
        return course;
    }

    private CourseDetailEntity getRequiredDetail(Long courseId, Long detailId) {
        CourseDetailEntity detail = courseMapper.selectCourseDetail(courseId, detailId);
        if (detail == null) throw BusinessException.of(CommonCode.COURSE_DETAIL_NOT_FOUND);
        return detail;
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void validateRequiredText(String value, String message) {
        if (value != null && !StringUtils.hasText(value)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, message);
        }
    }

    private String trimNullable(String value) {
        return value == null ? null : value.trim();
    }

    private CourseVo toCourseVo(CourseEntity source) {
        CourseVo target = new CourseVo();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    private CourseDetailVo toDetailVo(CourseDetailEntity source) {
        CourseDetailVo target = new CourseDetailVo();
        BeanUtils.copyProperties(source, target);
        return target;
    }
}
