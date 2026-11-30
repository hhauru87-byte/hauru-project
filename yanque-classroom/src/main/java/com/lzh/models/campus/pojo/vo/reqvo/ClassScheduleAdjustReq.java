package com.lzh.models.campus.pojo.vo.reqvo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 手动调整班级某一天的课表类型。
 *
 * <p>修改后服务端会从该日期开始重新排列后续课程内容，前端不需要自行移动日期。</p>
 */
@Data
public class ClassScheduleAdjustReq {

    @NotBlank(message = "课表类型不能为空")
    @Pattern(regexp = "CLASS|SELF_STUDY|REST|HOLIDAY",
            message = "课表类型只能是上课、自习、休息或节假日")
    private String classType;
}
