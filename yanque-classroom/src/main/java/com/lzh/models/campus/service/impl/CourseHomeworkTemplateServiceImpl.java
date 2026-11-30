package com.lzh.models.campus.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.HomeworkFileTypes;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.models.campus.mapper.CourseHomeworkTemplateMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.entity.CourseHomeworkTemplateEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CourseHomeworkTemplateSaveReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseHomeworkTemplateVo;
import com.lzh.models.campus.service.CourseHomeworkTemplateService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * 课程作业标准业务实现。
 *
 * <p>线下课程严格按 dayNumber 关联每天的大纲；线上课程按 stageName 关联阶段。</p>
 */
@Service
public class CourseHomeworkTemplateServiceImpl implements CourseHomeworkTemplateService {

    private static final String ONLINE = "ONLINE";
    private static final String OFFLINE = "OFFLINE";

    private final CourseMapper courseMapper;
    private final CourseHomeworkTemplateMapper templateMapper;

    public CourseHomeworkTemplateServiceImpl(CourseMapper courseMapper,
                                               CourseHomeworkTemplateMapper templateMapper) {
        this.courseMapper = courseMapper;
        this.templateMapper = templateMapper;
    }

    /** 查询指定课程的全部作业标准。 */
    @Override
    public List<CourseHomeworkTemplateVo> list(Long courseId) {
        getRequiredCourse(courseId);
        return templateMapper.selectByCourseId(courseId).stream().map(this::toVo).toList();
    }

    /** 查询作业标准并确保它属于路径中的课程。 */
    @Override
    public CourseHomeworkTemplateVo get(Long courseId, Long templateId) {
        getRequiredCourse(courseId);
        return toVo(getRequiredTemplate(courseId, templateId));
    }

    /** 创建作业标准，上传成功后此接口只保存 objectKey 和原文件名。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long courseId, CourseHomeworkTemplateSaveReq req) {
        CourseEntity course = getRequiredCourse(courseId);
        CourseHomeworkTemplateEntity template = buildAndValidate(course, req, null);
        if (templateMapper.insert(template) != 1) {
            throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_OPERATION_FAILED, "新增作业标准失败");
        }
        return template.getId();
    }

    /** 修改维度、文件、状态和备注；唯一性校验排除当前记录。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long courseId, Long templateId, CourseHomeworkTemplateSaveReq req) {
        CourseEntity course = getRequiredCourse(courseId);
        getRequiredTemplate(courseId, templateId);
        CourseHomeworkTemplateEntity template = buildAndValidate(course, req, templateId);
        template.setId(templateId);
        if (templateMapper.update(template) != 1) {
            throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_OPERATION_FAILED, "修改作业标准失败");
        }
    }

    /** 删除数据库归属关系；对象文件保留，避免误删仍被历史记录引用的内容。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long courseId, Long templateId) {
        getRequiredCourse(courseId);
        getRequiredTemplate(courseId, templateId);
        if (templateMapper.deleteById(templateId) != 1) {
            throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_OPERATION_FAILED, "删除作业标准失败");
        }
    }

    /** 按课程模式规范化维度并完成文件路径、详情存在性和唯一性校验。 */
    private CourseHomeworkTemplateEntity buildAndValidate(CourseEntity course,
                                                            CourseHomeworkTemplateSaveReq req,
                                                            Long excludeId) {
        String objectKey = req.getContentObjectKey().trim();
        String expectedPrefix = TosPreSignedUrlService.HOMEWORK_TEMPLATE_PREFIX + course.getId() + "/";
        if (!objectKey.startsWith(expectedPrefix) || objectKey.contains("..") || objectKey.contains("\\")) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID,
                    "作业标准文件路径必须属于当前课程");
        }
        String fileName = req.getContentFileName().trim();
        String objectExtension = HomeworkFileTypes.requireExtension(objectKey);
        String fileExtension = HomeworkFileTypes.requireExtension(fileName);
        if (!objectExtension.equals(fileExtension)) {
            throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID, "对象Key与原文件扩展名不一致");
        }

        List<CourseDetailEntity> details = courseMapper.selectCourseDetails(course.getId(), course.getTeachingMode());
        CourseHomeworkTemplateEntity template = new CourseHomeworkTemplateEntity();
        template.setCourseId(course.getId());
        template.setTeachingMode(course.getTeachingMode());
        if (OFFLINE.equals(course.getTeachingMode())) {
            if (req.getDayNumber() == null || StringUtils.hasText(req.getStageName())) {
                throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_DIMENSION_INVALID,
                        "线下课程只能按第几天配置作业标准");
            }
            boolean exists = details.stream().anyMatch(detail -> req.getDayNumber().equals(detail.getDayNumber()));
            if (!exists) {
                throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_DIMENSION_INVALID,
                        "课程中不存在第" + req.getDayNumber() + "天的详情");
            }
            template.setDayNumber(req.getDayNumber());
        } else if (ONLINE.equals(course.getTeachingMode())) {
            String stageName = trim(req.getStageName());
            if (!StringUtils.hasText(stageName) || req.getDayNumber() != null) {
                throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_DIMENSION_INVALID,
                        "线上课程只能按课程阶段配置作业标准");
            }
            boolean exists = details.stream().anyMatch(detail -> stageName.equals(detail.getStageName()));
            if (!exists) {
                throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_DIMENSION_INVALID,
                        "课程中不存在阶段：" + stageName);
            }
            template.setStageName(stageName);
        } else {
            throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_DIMENSION_INVALID, "课程上课方式不合法");
        }

        template.setContentObjectKey(objectKey);
        template.setContentFileName(fileName);
        template.setStatus(req.getStatus().trim().toUpperCase(Locale.ROOT));
        template.setRemark(trim(req.getRemark()));
        if (templateMapper.countDimension(template, excludeId) > 0) {
            throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_DUPLICATE);
        }
        return template;
    }

    /** 查询课程，不存在时统一抛出课程业务错误。 */
    private CourseEntity getRequiredCourse(Long courseId) {
        if (courseId == null || courseId <= 0) throw BusinessException.of(CommonCode.PARAM_ERROR, "课程ID不合法");
        CourseEntity course = courseMapper.selectCourseById(courseId);
        if (course == null) throw BusinessException.of(CommonCode.COURSE_NOT_FOUND);
        return course;
    }

    /** 查询模板并校验课程归属。 */
    private CourseHomeworkTemplateEntity getRequiredTemplate(Long courseId, Long templateId) {
        if (templateId == null || templateId <= 0) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "作业标准ID不合法");
        }
        CourseHomeworkTemplateEntity template = templateMapper.selectById(templateId);
        if (template == null || !courseId.equals(template.getCourseId())) {
            throw BusinessException.of(CommonCode.HOMEWORK_TEMPLATE_NOT_FOUND);
        }
        return template;
    }

    private CourseHomeworkTemplateVo toVo(CourseHomeworkTemplateEntity entity) {
        CourseHomeworkTemplateVo vo = new CourseHomeworkTemplateVo();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private String trim(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
