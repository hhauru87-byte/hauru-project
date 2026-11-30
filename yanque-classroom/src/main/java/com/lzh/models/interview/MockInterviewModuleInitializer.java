package com.lzh.models.interview;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 启动时幂等补齐模拟面试、最终消息和复盘所需的数据库结构。 */
@Component
@Order(150)
public class MockInterviewModuleInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public MockInterviewModuleInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureStudentResumeColumns();
        jdbc.execute("""
                create table if not exists mock_interview_session(
                    id bigint primary key auto_increment,
                    student_id bigint not null comment '会话所属学生',
                    resume_object_key varchar(500) not null comment '本场面试使用的简历对象Key',
                    resume_file_name varchar(255) not null comment '本场面试使用的简历文件名',
                    resume_text_snapshot mediumtext not null comment '创建会话时的简历文本快照',
                    profile_json json null comment '结构化候选人画像',
                    profile_status varchar(30) not null comment 'PROFILE_PROCESSING/PROFILE_SUCCESS/PROFILE_FAILED',
                    profile_error_message varchar(500) null,
                    profile_generated_at datetime null,
                    status varchar(30) not null default 'PROFILE_READY' comment 'PROFILE_READY/IN_PROGRESS/FINISHED',
                    current_question_id bigint null,
                    current_question text null,
                    asked_question_ids json null,
                    current_question_follow_up_count int not null default 0,
                    version int not null default 0 comment '会话CAS版本号',
                    started_at datetime null,
                    finished_at datetime null,
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    key idx_mock_interview_student(student_id, created_at),
                    key idx_mock_interview_status(status, updated_at)
                ) engine=InnoDB default charset=utf8mb4 comment='模拟面试会话'
                """);
        jdbc.execute("""
                create table if not exists mock_interview_message(
                    id bigint primary key auto_increment,
                    session_id bigint not null,
                    role varchar(20) not null comment 'STUDENT/ASSISTANT',
                    request_id varchar(80) null comment '一轮回答幂等标识',
                    content text not null,
                    created_at datetime not null default current_timestamp,
                    key idx_mock_interview_message_session(session_id, id),
                    unique key uk_mock_interview_message_request(session_id,request_id,role)
                ) engine=InnoDB default charset=utf8mb4 comment='模拟面试最终消息'
                """);
        jdbc.execute("""
                create table if not exists interview_question_bank(
                    id bigint primary key auto_increment,
                    question varchar(1000) not null,
                    category varchar(100) not null,
                    sub_category varchar(100) null,
                    project_name varchar(150) null,
                    module_name varchar(150) null,
                    question_scene varchar(100) null,
                    difficulty varchar(30) not null default '中等',
                    tags varchar(500) null,
                    reference_answer text null,
                    analysis text null,
                    appear_count int not null default 0,
                    enabled tinyint not null default 1,
                    created_at datetime not null default current_timestamp,
                    unique key uk_interview_question(question(500)),
                    key idx_interview_question_enabled(enabled,category)
                ) engine=InnoDB default charset=utf8mb4 comment='模拟面试候选题库'
                """);
        seedQuestionBank();
        jdbc.execute("""
                create table if not exists mock_interview_voice_answer(
                    id bigint primary key auto_increment,
                    session_id bigint not null,
                    student_id bigint not null,
                    request_id varchar(64) not null,
                    audio_object_key varchar(500) not null,
                    audio_file_name varchar(255) not null,
                    audio_file_size bigint not null,
                    asr_task_id varchar(64) null,
                    status varchar(32) not null comment 'PENDING/PROCESSING/TRANSCRIBED/ANSWER_PROCESSING/SUCCESS/FAILED',
                    transcript text null,
                    asr_raw_json longtext null,
                    error_message varchar(500) null,
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    unique key uk_mock_voice_answer_request(session_id,request_id),
                    key idx_mock_voice_answer_status(status,updated_at)
                ) engine=InnoDB default charset=utf8mb4 comment='模拟面试每轮语音回答'
                """);
        jdbc.execute("""
                create table if not exists interview_review_record(
                    id bigint primary key auto_increment,
                    student_id bigint not null,
                    mock_interview_session_id bigint null comment '由模拟面试自动生成时关联的会话',
                    source_type varchar(20) not null default 'MOCK_INTERVIEW' comment 'MOCK_INTERVIEW/RECORDING',
                    audio_object_key varchar(500) null comment '真实面试录音对象Key',
                    audio_file_name varchar(255) null comment '真实面试录音文件名',
                    audio_file_size bigint null comment '真实面试录音字节数',
                    transcript_status varchar(32) null comment 'PENDING/PROCESSING/SUCCESS/FAILED',
                    transcript_task_id varchar(64) null comment '豆包录音识别任务ID',
                    transcript_raw_json longtext null comment '豆包原始识别结果',
                    transcript_error_message varchar(500) null,
                    transcript_started_at datetime null,
                    transcript_completed_at datetime null,
                    interview_time datetime null,
                    company_name varchar(120) null,
                    job_name varchar(120) null,
                    remark varchar(500) null,
                    dialogue_json json null comment '结构化面试对话',
                    report_status varchar(20) not null default 'PROCESSING' comment 'PROCESSING/SUCCESS/FAILED',
                    report_json json null comment '结构化复盘报告',
                    report_error_message varchar(500) null,
                    report_generated_at datetime null,
                    created_by bigint null comment '管理端代建时的用户ID',
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    unique key uk_interview_review_mock_session(mock_interview_session_id),
                    key idx_interview_review_student(student_id, created_at),
                    key idx_interview_review_status(report_status, updated_at)
                ) engine=InnoDB default charset=utf8mb4 comment='面试复盘记录'
                """);
        ensureReviewColumns();
        ensureColumn("mock_interview_session", "version", "int not null default 0 comment '会话CAS版本号'");
        ensureColumn("mock_interview_message", "request_id", "varchar(80) null comment '一轮回答幂等标识'");
        ensureIndex("mock_interview_message", "uk_mock_interview_message_request",
                "unique index uk_mock_interview_message_request(session_id,request_id,role)");
    }

    private void seedQuestionBank() {
        insertQuestion("请介绍一个你最熟悉的项目，以及你在其中承担的职责。", "项目经验", "项目深挖", "中等", "项目,职责,技术选型");
        insertQuestion("项目中遇到过最难定位的问题是什么，你是怎样排查和解决的？", "项目经验", "故障排查", "中等", "排查,故障,复盘");
        insertQuestion("请说明一次你为保证接口幂等性所做的设计。", "后端开发", "系统设计", "中等", "Java,接口,幂等");
        insertQuestion("MySQL 索引在什么情况下可能失效，你会怎样验证执行计划？", "数据库", "MySQL", "中等", "MySQL,索引,执行计划");
        insertQuestion("缓存与数据库出现不一致时，你会如何分析并选择解决方案？", "后端开发", "Redis", "中等", "Redis,缓存,一致性");
        insertQuestion("Spring 事务失效的常见原因有哪些？", "后端开发", "Spring", "中等", "Spring,事务,Java");
        insertQuestion("请举例说明你如何处理并发请求带来的数据一致性问题。", "系统设计", "并发", "中等", "并发,CAS,锁,一致性");
        insertQuestion("如果线上接口突然变慢，你会按照什么顺序排查？", "工程能力", "性能排查", "中等", "性能,监控,排查");
    }

    private void insertQuestion(String question, String category, String subCategory,
            String difficulty, String tags) {
        jdbc.update("""
                insert ignore into interview_question_bank(question,category,sub_category,difficulty,tags)
                values(?,?,?,?,?)
                """, question, category, subCategory, difficulty, tags);
    }

    private void ensureReviewColumns() {
        ensureColumn("interview_review_record", "audio_object_key", "varchar(500) null comment '真实面试录音对象Key'");
        ensureColumn("interview_review_record", "audio_file_name", "varchar(255) null comment '真实面试录音文件名'");
        ensureColumn("interview_review_record", "audio_file_size", "bigint null comment '真实面试录音字节数'");
        ensureColumn("interview_review_record", "transcript_status", "varchar(32) null comment 'PENDING/PROCESSING/SUCCESS/FAILED'");
        ensureColumn("interview_review_record", "transcript_task_id", "varchar(64) null comment '豆包录音识别任务ID'");
        ensureColumn("interview_review_record", "transcript_raw_json", "longtext null comment '豆包原始识别结果'");
        ensureColumn("interview_review_record", "transcript_error_message", "varchar(500) null");
        ensureColumn("interview_review_record", "transcript_started_at", "datetime null");
        ensureColumn("interview_review_record", "transcript_completed_at", "datetime null");
    }

    private void ensureStudentResumeColumns() {
        ensureColumn("student", "resume_object_key", "varchar(500) null comment '当前简历对象Key'");
        ensureColumn("student", "resume_file_name", "varchar(255) null comment '当前简历文件名'");
        ensureColumn("student", "resume_file_size", "bigint null comment '当前简历字节数'");
        ensureColumn("student", "resume_uploaded_at", "datetime null comment '当前简历上传时间'");
        ensureColumn("student", "resume_text", "mediumtext null comment '当前简历解析文本'");
        ensureColumn("student", "resume_parse_status", "varchar(30) null comment 'PARSE_PENDING/PROCESSING/SUCCESS/FAILED'");
        ensureColumn("student", "resume_parse_error_message", "varchar(500) null");
        ensureColumn("student", "resume_parsed_at", "datetime null");
    }

    /** 查询当前数据库元数据后再升级字段，重复启动不会反复执行 ALTER TABLE。 */
    private void ensureColumn(String table, String column, String definition) {
        Integer count = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema=database() and table_name=? and column_name=?
                """, Integer.class, table, column);
        if (count != null && count == 0) {
            jdbc.execute("alter table " + table + " add column " + column + " " + definition);
        }
    }

    private void ensureIndex(String table, String index, String definition) {
        Integer count = jdbc.queryForObject("""
                select count(*) from information_schema.statistics
                where table_schema=database() and table_name=? and index_name=?
                """, Integer.class, table, index);
        if (count != null && count == 0) jdbc.execute("alter table " + table + " add " + definition);
    }
}
