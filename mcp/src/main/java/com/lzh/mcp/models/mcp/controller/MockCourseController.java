package com.lzh.mcp.models.mcp.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 课堂演示课程 Mock 接口。
 *
 * @author lzh
 */
@RestController
public class MockCourseController {

    /**
     * 查询课程列表。
     *
     * @param keyword 课程关键词
     * @return 课程列表
     */
    @GetMapping("/mock/courses")
    public Map<String, Object> listCourses(@RequestParam(required = false) String keyword) {
        // 1、构造课堂演示课程数据。
        List<Map<String, Object>> courseList = new ArrayList<Map<String, Object>>();
        courseList.add(buildCourse("MCP 入门与最小 Server", "MCP", 99));
        courseList.add(buildCourse("动态 Tool 与 API 创作", "MCP", 129));
        courseList.add(buildCourse("Java AI 应用开发", "Java", 199));

        // 2、根据关键词做最简单的过滤。
        List<Map<String, Object>> matchedList = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> course : courseList) {
            String courseName = String.valueOf(course.get("courseName"));
            String tag = String.valueOf(course.get("tag"));
            if (keyword == null || keyword.trim().isEmpty()
                    || courseName.toLowerCase().contains(keyword.trim().toLowerCase())
                    || tag.toLowerCase().contains(keyword.trim().toLowerCase())) {
                matchedList.add(course);
            }
        }

        // 3、返回适合 API 调试观察的结构。
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", true);
        result.put("keyword", keyword);
        result.put("total", matchedList.size());
        result.put("records", matchedList);
        return result;
    }

    /**
     * 构造课程数据。
     *
     * @param courseName 课程名称
     * @param tag        课程标签
     * @param price      课程价格
     * @return 课程 Map
     */
    private Map<String, Object> buildCourse(String courseName, String tag, Integer price) {
        Map<String, Object> course = new LinkedHashMap<String, Object>();
        course.put("courseName", courseName);
        course.put("tag", tag);
        course.put("price", price);
        return course;
    }
}
