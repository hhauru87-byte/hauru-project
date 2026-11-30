package com.lzh.models.homework.service;

import com.lzh.models.homework.pojo.vo.reqvo.HomeworkAnswerReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkCreateReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkQueryReq;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkClassOptionVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkLessonVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkPrepareVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkRecordVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

import java.time.LocalDate;
import java.util.List;

/** 管理端作业发布与答案发布业务。 */
public interface HomeworkService {
    PageResult<HomeworkRecordVo> query(HomeworkQueryReq query);
    HomeworkRecordVo get(Long id);
    List<HomeworkClassOptionVo> classOptions();
    List<HomeworkLessonVo> availableLessons(Long classId);
    HomeworkPrepareVo prepare(Long classId, LocalDate homeworkDate);
    Long create(HomeworkCreateReq req);
    void publishAnswer(Long id, HomeworkAnswerReq req);
    void delete(Long id);
}
