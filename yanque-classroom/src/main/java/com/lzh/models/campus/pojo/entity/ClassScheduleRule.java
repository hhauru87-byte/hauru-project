package com.lzh.models.campus.pojo.entity;

import lombok.Data;

import java.util.List;

/** sys_config 中 teaching.schedule.rule JSON 对应的排课规则。 */
@Data
public class ClassScheduleRule {
    private List<Integer> classDays;
    private List<Integer> selfStudyDays;
    private List<Integer> restDays;
    private Boolean holidayRest;
    /** 可选法定节假日列表，格式 yyyy-MM-dd；当前配置缺省时按空列表处理。 */
    private List<String> holidayDates;
}
