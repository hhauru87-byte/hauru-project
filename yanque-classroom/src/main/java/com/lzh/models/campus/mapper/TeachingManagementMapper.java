package com.lzh.models.campus.mapper;

import com.lzh.models.campus.pojo.entity.TeacherScheduleRow;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleSlotVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** 跨班级教学视图数据访问接口。 */
public interface TeachingManagementMapper {
    /** 只查询已分配讲师的正常课程，并按老师、日期稳定排序。 */
    List<TeacherScheduleRow> selectTeacherScheduleRows(@Param("startDate") LocalDate startDate,
                                                       @Param("endDate") LocalDate endDate);

    /** 查询日期窗口内全部正常课程槽位，包含尚未分配讲师的数据。 */
    List<TeacherScheduleSlotVo> selectTeacherScheduleSlots(@Param("startDate") LocalDate startDate,
                                                           @Param("endDate") LocalDate endDate);
}
