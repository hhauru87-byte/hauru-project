package com.lzh.models.homework.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.HomeworkFileTypes;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.models.homework.mapper.HomeworkMapper;
import com.lzh.models.homework.pojo.entity.HomeworkEntity;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkAnswerReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkCreateReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkQueryReq;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkClassOptionVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkLessonVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkPrepareVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkRecordVo;
import com.lzh.models.homework.service.HomeworkService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 作业管理业务实现。
 *
 * <p>班级、课程和当天教学内容全部以后端课表为准。前端只能选择正常上课日，
 * 不能通过伪造日期在自习、休息或节假日发布作业。</p>
 */
@Service
public class HomeworkServiceImpl implements HomeworkService {

    private final HomeworkMapper homeworkMapper;

    public HomeworkServiceImpl(HomeworkMapper homeworkMapper) {
        this.homeworkMapper = homeworkMapper;
    }

    /** 分页查询管理端作业，同时返回提交和批改统计。 */
    @Override
    public PageResult<HomeworkRecordVo> query(HomeworkQueryReq query) {
        query.setTitle(normalizeOptional(query.getTitle()));
        long total = homeworkMapper.countHomeworks(query);
        if (total == 0) {
            return new PageResult<>(query.getPageNum(), query.getPageSize(), 0L, List.of());
        }
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total,
                homeworkMapper.selectHomeworks(query, query.getOffset(), query.getPageSize()));
    }

    /** 查询作业详情，不存在时返回明确业务错误。 */
    @Override
    public HomeworkRecordVo get(Long id) {
        return getRequiredHomework(id);
    }

    /** 返回班级并携带课程、校区和正常上课日范围。 */
    @Override
    public List<HomeworkClassOptionVo> classOptions() {
        return homeworkMapper.selectClassOptions();
    }

    /** 返回可选正常上课日；已发布日期保留展示但由前端禁用。 */
    @Override
    public List<HomeworkLessonVo> availableLessons(Long classId) {
        getRequiredClass(classId);
        return homeworkMapper.selectAvailableLessons(classId);
    }

    /** 选择班级和日期后，由后端生成可信的课程信息与默认时间。 */
    @Override
    public HomeworkPrepareVo prepare(Long classId, LocalDate homeworkDate) {
        HomeworkClassOptionVo classOption = getRequiredClass(classId);
        HomeworkLessonVo lesson = getRequiredNormalLesson(classId, homeworkDate);
        if (lesson.getHomeworkId() != null || homeworkMapper.countDuplicate(classId, homeworkDate) > 0) {
            throw BusinessException.of(CommonCode.HOMEWORK_DUPLICATE);
        }

        HomeworkPrepareVo result = new HomeworkPrepareVo();
        result.setClassId(classId);
        result.setClassPeriod(classOption.getClassPeriod());
        result.setCourseId(classOption.getCourseId());
        result.setCourseName(classOption.getCourseName());
        result.setTeachingMode(classOption.getTeachingMode());
        result.setHomeworkDate(homeworkDate);
        result.setStageName(lesson.getStageName());
        result.setClassContent(lesson.getCourseContent());
        result.setTeacherName(lesson.getTeacherName());
        result.setDefaultTitle(classOption.getClassPeriod() + " · " + homeworkDate + " 作业");
        result.setStartTime(LocalDateTime.of(homeworkDate, LocalTime.MIN));
        result.setDeadline(LocalDateTime.of(homeworkDate, LocalTime.of(23, 59, 59)));
        return result;
    }

    /**
     * 发布作业。课程内容由当天课表反查，文件 Key 必须位于当前班级专属目录。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(HomeworkCreateReq req) {
        getRequiredClass(req.getClassId());
        HomeworkLessonVo lesson = getRequiredNormalLesson(req.getClassId(), req.getHomeworkDate());
        if (lesson.getHomeworkId() != null
                || homeworkMapper.countDuplicate(req.getClassId(), req.getHomeworkDate()) > 0) {
            throw BusinessException.of(CommonCode.HOMEWORK_DUPLICATE);
        }
        validateTime(req.getStartTime(), req.getDeadline());
        validateFile(req.getContentObjectKey(), req.getContentFileName(),
                TosPreSignedUrlService.HOMEWORK_CONTENT_PREFIX + req.getClassId() + "/", "作业文件");

        HomeworkEntity entity = new HomeworkEntity();
        entity.setTitle(req.getTitle().trim());
        entity.setContentObjectKey(req.getContentObjectKey().trim());
        entity.setContentFileName(req.getContentFileName().trim());
        entity.setClassId(req.getClassId());
        entity.setHomeworkDate(req.getHomeworkDate());
        entity.setClassContent(normalizeClassContent(lesson));
        entity.setStartTime(req.getStartTime());
        entity.setDeadline(req.getDeadline());
        entity.setRemark(normalizeOptional(req.getRemark()));

        if (homeworkMapper.insertHomework(entity) != 1) {
            throw BusinessException.of(CommonCode.HOMEWORK_OPERATION_FAILED, "发布作业失败");
        }
        return entity.getId();
    }

    /** 发布或替换答案文件，并同步设置学生端是否可见。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishAnswer(Long id, HomeworkAnswerReq req) {
        getRequiredHomework(id);
        validateFile(req.getAnswerObjectKey(), req.getAnswerFileName(),
                TosPreSignedUrlService.HOMEWORK_ANSWER_PREFIX + id + "/", "答案文件");
        if (homeworkMapper.updateAnswer(id, req.getAnswerObjectKey().trim(),
                req.getAnswerFileName().trim(), req.getAnswerStudentVisible()) != 1) {
            throw BusinessException.of(CommonCode.HOMEWORK_OPERATION_FAILED, "发布作业答案失败");
        }
    }

    /** 已有学生提交记录时禁止删除，避免生成孤立提交数据。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getRequiredHomework(id);
        if (homeworkMapper.countSubmissions(id) > 0) {
            throw BusinessException.of(CommonCode.HOMEWORK_HAS_SUBMISSIONS);
        }
        if (homeworkMapper.deleteHomework(id) != 1) {
            throw BusinessException.of(CommonCode.HOMEWORK_OPERATION_FAILED, "删除作业失败");
        }
    }

    /** 读取班级基本资料；没有正常课表不代表班级不存在。 */
    private HomeworkClassOptionVo getRequiredClass(Long classId) {
        HomeworkClassOptionVo classOption = homeworkMapper.selectClassOption(classId);
        if (classOption == null) {
            throw BusinessException.of(CommonCode.CLASS_NOT_FOUND);
        }
        return classOption;
    }

    /** 必须命中 class_type=CLASS 的实际课表记录。 */
    private HomeworkLessonVo getRequiredNormalLesson(Long classId, LocalDate homeworkDate) {
        HomeworkLessonVo lesson = homeworkMapper.selectClassLesson(classId, homeworkDate);
        if (lesson == null) {
            throw BusinessException.of(CommonCode.HOMEWORK_LESSON_REQUIRED);
        }
        return lesson;
    }

    /** 查询必须存在的作业。 */
    private HomeworkRecordVo getRequiredHomework(Long id) {
        HomeworkRecordVo homework = homeworkMapper.selectHomeworkById(id);
        if (homework == null) {
            throw BusinessException.of(CommonCode.HOMEWORK_NOT_FOUND);
        }
        return homework;
    }

    /** 截止时间必须晚于开放时间。 */
    private void validateTime(LocalDateTime startTime, LocalDateTime deadline) {
        if (!deadline.isAfter(startTime)) {
            throw BusinessException.of(CommonCode.HOMEWORK_TIME_INVALID);
        }
    }

    /** 同时校验目录归属与扩展名，防止把其它业务对象 Key 写入作业表。 */
    private void validateFile(String objectKey, String fileName, String requiredPrefix, String fieldName) {
        String normalizedKey = objectKey.trim();
        if (!normalizedKey.startsWith(requiredPrefix)) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID,
                    fieldName + "必须位于目录：" + requiredPrefix);
        }
        String keyExtension = HomeworkFileTypes.requireExtension(normalizedKey);
        String fileExtension = HomeworkFileTypes.requireExtension(fileName);
        if (!keyExtension.equals(fileExtension)) {
            throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID,
                    fieldName + "名称与对象Key扩展名不一致");
        }
    }

    /** 课表可能保留空内容，响应中使用课程阶段作为可读兜底。 */
    private String normalizeClassContent(HomeworkLessonVo lesson) {
        if (StringUtils.hasText(lesson.getCourseContent())) return lesson.getCourseContent().trim();
        if (StringUtils.hasText(lesson.getStageName())) return lesson.getStageName().trim();
        return "正常上课";
    }

    /** 空白可选文本统一转换为 null。 */
    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
