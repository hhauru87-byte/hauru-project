package com.lzh.models.exam.service;

import com.lzh.models.exam.mapper.ExamMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * 考试发布列表 SQL 集成测试。
 *
 * <p>开发库启用了 MySQL ONLY_FULL_GROUP_BY。测试直接执行真实 Mapper，
 * 防止聚合统计再次导致已发布考试和人工阅卷入口整体加载失败。</p>
 */
@SpringBootTest
class ExamWorkflowDataProbeTest {

    @Autowired
    private ExamMapper mapper;

    @Test
    void publishedExamQuerySupportsOnlyFullGroupBy() {
        assertDoesNotThrow(() -> mapper.selectExams(null, null));
    }
}