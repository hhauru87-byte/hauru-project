package com.lzh.models.campus.mapper;

import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CourseQueryReq;
import com.lzh.models.campus.pojo.vo.resvo.CourseClassVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseScheduleExportRow;
import com.lzh.models.campus.pojo.vo.resvo.CourseTeacherVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 课程与课程详情 Mapper，对应 {@code mapper/campus/CourseMapper.xml}。
 */
public interface CourseMapper {

    /** 统计满足筛选条件的课程数量。 */
    long countCourses(@Param("query") CourseQueryReq query);

    /** 分页查询课程，并同时汇总详情、班级和讲师数量。 */
    List<CourseEntity> selectCourses(@Param("query") CourseQueryReq query,
                                      @Param("offset") int offset,
                                      @Param("pageSize") int pageSize);

    /** 根据主键查询课程及其关联统计。 */
    CourseEntity selectCourseById(@Param("id") Long id);

    /** 在详情顺序变更前锁定课程行，串行化同一课程的排课大纲修改。 */
    CourseEntity selectCourseByIdForUpdate(@Param("id") Long id);

    /** 判断课程名称是否与其它课程重复。 */
    long countCourseName(@Param("courseName") String courseName,
                         @Param("excludeId") Long excludeId);

    /** 新增课程并回填主键。 */
    int insertCourse(CourseEntity course);

    /** 动态更新课程的非空字段。 */
    int updateCourse(CourseEntity course);

    /** 删除课程主表记录。 */
    int deleteCourse(@Param("id") Long id);

    /** 统计班级或实际课表对课程的引用，避免删除后留下孤儿数据。 */
    long countCourseReferences(@Param("courseId") Long courseId);

    /** 查询课程详情，线下课程按 day_number 排序，线上课程按创建顺序排序。 */
    List<CourseDetailEntity> selectCourseDetails(@Param("courseId") Long courseId,
                                                  @Param("teachingMode") String teachingMode);

    /** 查询某一条课程详情，并限定其必须属于当前课程。 */
    CourseDetailEntity selectCourseDetail(@Param("courseId") Long courseId,
                                           @Param("detailId") Long detailId);

    /** 统计课程详情数量，用于计算新增详情的合法插入位置。 */
    int countCourseDetails(@Param("courseId") Long courseId);

    /** 新增课程详情并回填主键。 */
    int insertCourseDetail(CourseDetailEntity detail);

    /** 修改课程详情文本；线上课程通过 clearClassContent 清空线下专属字段。 */
    int updateCourseDetailFields(@Param("detail") CourseDetailEntity detail,
                                 @Param("clearClassContent") boolean clearClassContent);

    /** 将单条详情临时或最终放到指定天数。 */
    int updateCourseDetailDay(@Param("detailId") Long detailId,
                              @Param("dayNumber") Integer dayNumber);

    /** 插入前将目标位置及之后的天数整体后移。 */
    int increaseDayNumbersFrom(@Param("courseId") Long courseId,
                               @Param("fromDay") int fromDay);

    /** 前移详情时，将目标区间内的原详情整体后移。 */
    int increaseDayNumbersBetween(@Param("courseId") Long courseId,
                                  @Param("fromDay") int fromDay,
                                  @Param("toDay") int toDay);

    /** 后移详情时，将目标区间内的原详情整体前移。 */
    int decreaseDayNumbersBetween(@Param("courseId") Long courseId,
                                  @Param("fromDay") int fromDay,
                                  @Param("toDay") int toDay);

    /** 删除详情后将后续天数整体前移，保持顺序连续。 */
    int decreaseDayNumbersAfter(@Param("courseId") Long courseId,
                                @Param("deletedDay") int deletedDay);

    /** 统计实际课表对课程详情的引用。 */
    long countDetailScheduleReferences(@Param("detailId") Long detailId);

    /** 删除指定课程详情。 */
    int deleteCourseDetail(@Param("detailId") Long detailId);

    /** 删除未被班级使用的课程时，一并删除其课程大纲。 */
    int deleteCourseDetails(@Param("courseId") Long courseId);

    /** 查询使用当前课程的班级及其课表范围。 */
    List<CourseClassVo> selectCourseClasses(@Param("courseId") Long courseId);

    /** 从已排课数据中汇总实际承担该课程的讲师。 */
    List<CourseTeacherVo> selectCourseTeachers(@Param("courseId") Long courseId);

    /** 查询 Excel 导出所需的实际班级课表明细。 */
    List<CourseScheduleExportRow> selectCourseScheduleRows(@Param("courseId") Long courseId);
}
