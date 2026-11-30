package com.lzh.models.homework.mapper;

import com.lzh.models.homework.pojo.entity.HomeworkEntity;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkQueryReq;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkClassOptionVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkLessonVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkRecordVo;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** 作业管理数据访问接口。 */
public interface HomeworkMapper {
    long countHomeworks(@Param("query") HomeworkQueryReq query);
    List<HomeworkRecordVo> selectHomeworks(@Param("query") HomeworkQueryReq query,
                                           @Param("offset") int offset, @Param("pageSize") int pageSize);
    HomeworkRecordVo selectHomeworkById(@Param("id") Long id);
    List<HomeworkClassOptionVo> selectClassOptions();
    HomeworkClassOptionVo selectClassOption(@Param("classId") Long classId);
    List<HomeworkLessonVo> selectAvailableLessons(@Param("classId") Long classId);
    HomeworkLessonVo selectClassLesson(@Param("classId") Long classId,
                                       @Param("homeworkDate") LocalDate homeworkDate);
    long countDuplicate(@Param("classId") Long classId, @Param("homeworkDate") LocalDate homeworkDate);
    long countSubmissions(@Param("homeworkId") Long homeworkId);
    int insertHomework(HomeworkEntity entity);
    int updateAnswer(@Param("id") Long id, @Param("answerObjectKey") String answerObjectKey,
                     @Param("answerFileName") String answerFileName,
                     @Param("answerStudentVisible") Boolean answerStudentVisible);
    int deleteHomework(@Param("id") Long id);
}
