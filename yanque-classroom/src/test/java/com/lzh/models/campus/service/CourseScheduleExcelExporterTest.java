package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.resvo.CourseClassVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseDetailVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseScheduleExportRow;
import com.lzh.models.campus.pojo.vo.resvo.CourseTeacherVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseVo;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Excel 课表文件结构与公式安全测试。 */
class CourseScheduleExcelExporterTest {

    private final CourseScheduleExcelExporter exporter = new CourseScheduleExcelExporter();

    /** 验证导出文件可被 POI 重新打开、包含三个工作表且没有公式单元格。 */
    @Test
    void shouldCreateReadableWorkbookWithoutFormulas() throws Exception {
        CourseVo course = new CourseVo();
        course.setCourseName("Java 就业班");
        course.setCourseDays(100);
        course.setTeachingMode("OFFLINE");
        course.setMaterialPath("D:/course/java");

        CourseDetailVo detail = new CourseDetailVo();
        detail.setDayNumber(1);
        detail.setStageName("Java 基础");
        detail.setClassContent("变量、流程控制与练习");

        CourseClassVo courseClass = new CourseClassVo();
        courseClass.setId(1L);
        courseClass.setClassPeriod("Java-001");
        courseClass.setCampusLocation("杭州校区");
        courseClass.setHeadTeacherName("班主任1");
        courseClass.setScheduleCount(1L);

        CourseTeacherVo teacher = new CourseTeacherVo();
        teacher.setId(9L);
        teacher.setTeacherName("老师1");
        teacher.setLessonCount(1L);

        CourseScheduleExportRow row = new CourseScheduleExportRow();
        row.setClassPeriod("Java-001");
        row.setCampusLocation("杭州校区");
        row.setScheduleDate(LocalDate.of(2026, 8, 27));
        row.setDayNumber(1);
        row.setStageName("Java 基础");
        row.setCourseContent("变量、流程控制与练习");
        row.setClassType("CLASS");
        row.setTeacherName("老师1");

        byte[] content = exporter.export(course, List.of(detail), List.of(courseClass),
                List.of(teacher), List.of(row));

        assertTrue(content.length > 0);
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            assertEquals(3, workbook.getNumberOfSheets());
            assertEquals("课程大纲", workbook.getSheetAt(0).getSheetName());
            assertEquals("班级课表", workbook.getSheetAt(1).getSheetName());
            assertEquals("关联资源", workbook.getSheetAt(2).getSheetName());
            workbook.forEach(sheet -> sheet.forEach(sheetRow -> sheetRow.forEach(cell ->
                    assertTrue(cell.getCellType() != CellType.FORMULA, "导出文件不应包含公式"))));
        }
    }
}
