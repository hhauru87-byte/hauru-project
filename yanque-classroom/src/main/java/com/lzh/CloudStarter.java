package com.lzh;


import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


/**
 * Spring Boot 应用启动入口。
 */
@Slf4j
// 只扫描真正存放 Mapper 接口的包，不能扫描 models 根包，否则 Service 接口也会被注册成 MyBatis 代理。
@MapperScan({
        "com.lzh.models.users.mapper",
        "com.lzh.models.system.mapper",
        // 校区模块的 MyBatis Mapper，新增业务模块时必须同步纳入扫描范围。
        "com.lzh.models.campus.mapper",
        // 作业发布、答案发布与学生提交统计 Mapper。
        "com.lzh.models.homework.mapper",
        // 考试题库、组卷、考试安排和阅卷 Mapper。
        "com.lzh.models.exam.mapper",
        // 学生端 AI 问答会话与消息 Mapper。
        "com.lzh.models.aichat.mapper"
})
@SpringBootApplication
@EnableScheduling
public class CloudStarter {
    /**
     * 启动 Spring 容器，并自动扫描 com.lzh 下的组件。
     */
    public static void main(String[] args) {
        log.info("\"\uD83D\uDE80 应用正在启动...\"");
        SpringApplication.run(CloudStarter.class, args);
        log.info("\"\uD83D\uDE80 应用启动成功！\"");
    }

}
