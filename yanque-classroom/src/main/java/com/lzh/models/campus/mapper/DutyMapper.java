package com.lzh.models.campus.mapper;

import com.lzh.models.campus.pojo.entity.ClassDutyEntity;
import com.lzh.models.campus.pojo.entity.DutyScheduleCandidate;
import com.lzh.models.campus.pojo.vo.reqvo.DutyQueryReq;
import com.lzh.models.campus.pojo.vo.resvo.DutyRecordVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** 全局值班管理数据访问接口。 */
public interface DutyMapper {
    long countDuties(@Param("query") DutyQueryReq query);
    List<DutyRecordVo> selectDuties(@Param("query") DutyQueryReq query,
                                    @Param("offset") int offset, @Param("pageSize") int pageSize);
    DutyRecordVo selectDutyById(@Param("id") Long id);
    List<DutyRecordVo> selectDutiesByDate(@Param("dutyDate") LocalDate dutyDate);
    List<DutyScheduleCandidate> selectDutyScheduleCandidates(@Param("dutyDate") LocalDate dutyDate);
    long countActiveTeacher(@Param("teacherId") Long teacherId);
    long countCampus(@Param("campusId") Long campusId);
    long countDuplicateDuty(@Param("classId") Long classId, @Param("campusId") Long campusId,
                            @Param("dutyDate") LocalDate dutyDate, @Param("dutyType") String dutyType,
                            @Param("excludeId") Long excludeId);
    long countTeacherConflict(@Param("teacherId") Long teacherId, @Param("dutyDate") LocalDate dutyDate,
                              @Param("startTime") String startTime, @Param("endTime") String endTime,
                              @Param("excludeId") Long excludeId);
    int insertDuty(ClassDutyEntity entity);
    int updateDuty(ClassDutyEntity entity);
    int deleteDuty(@Param("id") Long id);
    int deleteDutiesByDate(@Param("dutyDate") LocalDate dutyDate);
}
