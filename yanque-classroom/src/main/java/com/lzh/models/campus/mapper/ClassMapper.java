package com.lzh.models.campus.mapper;

import com.lzh.models.campus.pojo.entity.ClassDutyEntity;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleEntity;
import com.lzh.models.campus.pojo.vo.reqvo.ClassQueryReq;
import com.lzh.models.campus.pojo.vo.resvo.ClassLecturerVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassOptionItemVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleSummaryVo;
import com.lzh.models.campus.pojo.vo.resvo.ClassStageVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** 班级、班级值班和班级课表数据访问接口。 */
public interface ClassMapper {

    long countClasses(@Param("query") ClassQueryReq query);

    List<ClassEntity> selectClasses(@Param("query") ClassQueryReq query,
                                    @Param("offset") int offset,
                                    @Param("pageSize") int pageSize);

    ClassEntity selectClassById(@Param("id") Long id);

    /** 课表生成等结构修改前锁定班级主表记录。 */
    ClassEntity selectClassByIdForUpdate(@Param("id") Long id);

    int insertClass(ClassEntity entity);

    int updateClass(ClassEntity entity);

    int deleteClass(@Param("id") Long id);

    long countClassSchedules(@Param("classId") Long classId);

    long countClassDuties(@Param("classId") Long classId);
    /** 统计调整日期及之后的值班，防止动态重排破坏值班依赖。 */
    long countClassDutiesFromDate(@Param("classId") Long classId,
                                  @Param("scheduleDate") LocalDate scheduleDate);

    long countCampus(@Param("campusId") Long campusId);

    /** 校验用户必须为启用状态且拥有指定启用角色。 */
    long countActiveUserRole(@Param("userId") Long userId,
                             @Param("roleCode") String roleCode);

    List<ClassOptionItemVo> selectCampusOptions();

    List<ClassOptionItemVo> selectCourseOptions();

    List<ClassOptionItemVo> selectUserOptionsByRole(@Param("roleCode") String roleCode);

    List<ClassLecturerVo> selectClassLecturers(@Param("classId") Long classId);

    List<ClassDutyEntity> selectClassDuties(@Param("classId") Long classId,
                                            @Param("dateFrom") LocalDate dateFrom,
                                            @Param("dateTo") LocalDate dateTo);

    ClassDutyEntity selectClassDuty(@Param("classId") Long classId,
                                    @Param("dutyId") Long dutyId);

    long countDuplicateDuty(@Param("classId") Long classId,
                            @Param("dutyDate") LocalDate dutyDate,
                            @Param("dutyType") String dutyType,
                            @Param("excludeId") Long excludeId);

    /** 判断讲师在相交时间段内是否已经承担其它值班。 */
    long countDutyTeacherConflict(@Param("teacherId") Long teacherId,
                                  @Param("dutyDate") LocalDate dutyDate,
                                  @Param("startTime") String startTime,
                                  @Param("endTime") String endTime,
                                  @Param("excludeId") Long excludeId);

    /** 返回班级指定日期的课表类型，用于校验值班是否有对应日程。 */
    String selectScheduleType(@Param("classId") Long classId,
                              @Param("scheduleDate") LocalDate scheduleDate);

    int insertClassDuty(ClassDutyEntity duty);

    int updateClassDuty(ClassDutyEntity duty);

    int deleteClassDuty(@Param("dutyId") Long dutyId);

    String selectConfigValue(@Param("key") String key);

    List<ClassScheduleEntity> selectClassSchedules(@Param("classId") Long classId);

    ClassScheduleSummaryVo selectScheduleSummary(@Param("classId") Long classId);

    int deleteClassSchedules(@Param("classId") Long classId);
    /** 删除指定日期及之后的旧日程，为动态重排写入新尾段。 */
    int deleteClassSchedulesFromDate(@Param("classId") Long classId,
                                     @Param("scheduleDate") LocalDate scheduleDate);

    /** 检查讲师在调整后的日期是否已被其它班级占用。 */
    long countScheduleTeacherConflict(@Param("classId") Long classId,
                                      @Param("teacherId") Long teacherId,
                                      @Param("scheduleDate") LocalDate scheduleDate);

    int insertClassSchedules(@Param("items") List<ClassScheduleEntity> items);

    List<ClassStageVo> selectClassStages(@Param("classId") Long classId);

    long countClassStage(@Param("classId") Long classId,
                         @Param("stageName") String stageName);

    /** 检查讲师是否在同一批阶段日期中被其它班级占用。 */
    long countStageTeacherConflict(@Param("classId") Long classId,
                                   @Param("stageName") String stageName,
                                   @Param("teacherId") Long teacherId);

    int assignStageTeacher(@Param("classId") Long classId,
                           @Param("stageName") String stageName,
                           @Param("teacherId") Long teacherId);

    /** 给班级指定日期的正常课程设置讲师。 */
    int assignScheduleTeacher(@Param("classId") Long classId,
                              @Param("scheduleDate") LocalDate scheduleDate,
                              @Param("teacherId") Long teacherId);
}
