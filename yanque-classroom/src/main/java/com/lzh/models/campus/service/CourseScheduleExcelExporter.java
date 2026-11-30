package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.pojo.vo.resvo.CourseClassVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseDetailVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseScheduleExportRow;
import com.lzh.models.campus.pojo.vo.resvo.CourseTeacherVo;
import com.lzh.models.campus.pojo.vo.resvo.CourseVo;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 课程课表 Excel 生成器。
 *
 * <p>工作簿只写入静态值，不依赖 Excel 公式，避免不同办公软件打开时出现公式兼容错误。</p>
 */
@Component
public class CourseScheduleExcelExporter {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 生成包含课程大纲、班级课表和关联资源三个工作表的 xlsx 文件。 */
    public byte[] export(CourseVo course,
                         List<CourseDetailVo> details,
                         List<CourseClassVo> classes,
                         List<CourseTeacherVo> teachers,
                         List<CourseScheduleExportRow> scheduleRows) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Styles styles = new Styles(workbook);
            createOutlineSheet(workbook, styles, course, details);
            createScheduleSheet(workbook, styles, course, scheduleRows);
            createRelationsSheet(workbook, styles, course, classes, teachers);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw BusinessException.of(CommonCode.COURSE_OPERATION_FAILED, "课程课表导出失败");
        }
    }

    /** 课程大纲工作表：记录课程主信息及动态排序后的详情。 */
    private void createOutlineSheet(Workbook workbook, Styles styles, CourseVo course,
                                    List<CourseDetailVo> details) {
        Sheet sheet = workbook.createSheet("课程大纲");
        title(sheet, styles, course.getCourseName() + " · 课程大纲", 5);
        labelValueRow(sheet, styles, 2,
                new String[]{"上课方式", modeText(course.getTeachingMode()), "计划天数", String.valueOf(course.getCourseDays()), "资料路径", course.getMaterialPath()});
        header(sheet, styles, 4, new String[]{"第几天", "课程阶段", "课程内容", "上课方式", "计划天数", "课程资料"});

        int rowIndex = 5;
        for (CourseDetailVo detail : details) {
            Row row = sheet.createRow(rowIndex++);
            value(row, 0, detail.getDayNumber() == null ? "—" : "第 " + detail.getDayNumber() + " 天", styles.body);
            value(row, 1, detail.getStageName(), styles.body);
            value(row, 2, text(detail.getClassContent()), styles.bodyWrap);
            value(row, 3, modeText(course.getTeachingMode()), styles.body);
            value(row, 4, course.getCourseDays(), styles.body);
            value(row, 5, course.getMaterialPath(), styles.bodyWrap);
        }
        if (details.isEmpty()) {
            value(sheet.createRow(rowIndex), 0, "暂无课程详情", styles.empty);
            sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 5));
        }
        widths(sheet, 14, 26, 48, 14, 14, 44);
        sheet.createFreezePane(0, 5);
        sheet.setAutoFilter(new CellRangeAddress(4, Math.max(4, rowIndex - 1), 0, 5));
    }

    /** 班级课表工作表：导出当前课程已经生成的日期、内容和讲师安排。 */
    private void createScheduleSheet(Workbook workbook, Styles styles, CourseVo course,
                                     List<CourseScheduleExportRow> rows) {
        Sheet sheet = workbook.createSheet("班级课表");
        title(sheet, styles, course.getCourseName() + " · 班级课表", 8);
        header(sheet, styles, 2, new String[]{"班级期数", "校区", "上课日期", "星期", "课程日", "课程阶段", "课程内容", "类型", "讲师"});
        int rowIndex = 3;
        for (CourseScheduleExportRow item : rows) {
            Row row = sheet.createRow(rowIndex++);
            value(row, 0, item.getClassPeriod(), styles.body);
            value(row, 1, text(item.getCampusLocation()), styles.body);
            value(row, 2, item.getScheduleDate() == null ? "—" : item.getScheduleDate().format(DATE_FORMATTER), styles.body);
            value(row, 3, item.getScheduleDate() == null ? "—" : weekday(item.getScheduleDate().getDayOfWeek().getValue()), styles.body);
            value(row, 4, item.getDayNumber() == null ? "—" : item.getDayNumber(), styles.body);
            value(row, 5, text(item.getStageName()), styles.body);
            value(row, 6, item.getCourseContent(), styles.bodyWrap);
            value(row, 7, classTypeText(item.getClassType()), styles.body);
            value(row, 8, text(item.getTeacherName()), styles.body);
        }
        if (rows.isEmpty()) {
            value(sheet.createRow(rowIndex), 0, "暂无已生成的班级课表", styles.empty);
            sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 8));
        }
        widths(sheet, 18, 28, 15, 10, 10, 24, 48, 14, 18);
        sheet.createFreezePane(0, 3);
        sheet.setAutoFilter(new CellRangeAddress(2, Math.max(2, rowIndex - 1), 0, 8));
    }

    /** 关联资源工作表：帮助查看哪些班级、班主任和讲师正在使用本课程。 */
    private void createRelationsSheet(Workbook workbook, Styles styles, CourseVo course,
                                      List<CourseClassVo> classes, List<CourseTeacherVo> teachers) {
        Sheet sheet = workbook.createSheet("关联资源");
        title(sheet, styles, course.getCourseName() + " · 关联资源", 6);
        section(sheet, styles, 2, "关联班级（" + classes.size() + "）", 6);
        header(sheet, styles, 3, new String[]{"班级期数", "校区", "班主任", "课表数量", "首次排课", "最后排课", "班级ID"});
        int rowIndex = 4;
        for (CourseClassVo item : classes) {
            Row row = sheet.createRow(rowIndex++);
            value(row, 0, item.getClassPeriod(), styles.body);
            value(row, 1, text(item.getCampusLocation()), styles.body);
            value(row, 2, text(item.getHeadTeacherName()), styles.body);
            value(row, 3, item.getScheduleCount(), styles.body);
            value(row, 4, item.getFirstScheduleDate() == null ? "—" : item.getFirstScheduleDate(), styles.date);
            value(row, 5, item.getLastScheduleDate() == null ? "—" : item.getLastScheduleDate(), styles.date);
            value(row, 6, item.getId(), styles.body);
        }
        if (classes.isEmpty()) value(sheet.createRow(rowIndex++), 0, "暂无关联班级", styles.empty);

        rowIndex++;
        section(sheet, styles, rowIndex++, "实际授课讲师（" + teachers.size() + "）", 6);
        header(sheet, styles, rowIndex++, new String[]{"讲师", "联系电话", "授课班级", "承担阶段", "已排课节数", "讲师ID", "数据来源"});
        for (CourseTeacherVo item : teachers) {
            Row row = sheet.createRow(rowIndex++);
            value(row, 0, item.getTeacherName(), styles.body);
            value(row, 1, text(item.getPhone()), styles.body);
            value(row, 2, text(item.getClassPeriods()), styles.bodyWrap);
            value(row, 3, text(item.getStageNames()), styles.bodyWrap);
            value(row, 4, item.getLessonCount(), styles.body);
            value(row, 5, item.getId(), styles.body);
            value(row, 6, "班级实际课表", styles.body);
        }
        if (teachers.isEmpty()) value(sheet.createRow(rowIndex), 0, "暂无已分配讲师", styles.empty);
        widths(sheet, 20, 28, 34, 38, 16, 14, 18);
        sheet.createFreezePane(0, 4);
    }

    /** 创建整张工作表的标题行。 */
    private void title(Sheet sheet, Styles styles, String text, int lastColumn) {
        Row row = sheet.createRow(0);
        row.setHeightInPoints(34);
        value(row, 0, text, styles.title);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastColumn));
    }

    /** 创建一行左右成对的标签和值。 */
    private void labelValueRow(Sheet sheet, Styles styles, int rowIndex, String[] values) {
        Row row = sheet.createRow(rowIndex);
        for (int index = 0; index < values.length; index++) {
            value(row, index, values[index], index % 2 == 0 ? styles.label : styles.body);
        }
    }

    /** 创建表头。 */
    private void header(Sheet sheet, Styles styles, int rowIndex, String[] names) {
        Row row = sheet.createRow(rowIndex);
        row.setHeightInPoints(24);
        for (int index = 0; index < names.length; index++) value(row, index, names[index], styles.header);
    }

    /** 创建分区标题。 */
    private void section(Sheet sheet, Styles styles, int rowIndex, String name, int lastColumn) {
        Row row = sheet.createRow(rowIndex);
        value(row, 0, name, styles.section);
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, lastColumn));
    }

    /** 写入单元格，统一处理数字、日期和普通文本。 */
    private void value(Row row, int column, Object value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value instanceof Number number) cell.setCellValue(number.doubleValue());
        else if (value instanceof java.util.Date date) cell.setCellValue(date);
        else cell.setCellValue(value == null ? "" : String.valueOf(value));
        cell.setCellStyle(style);
    }

    /** 设置适合中文内容阅读的列宽。 */
    private void widths(Sheet sheet, int... widths) {
        for (int index = 0; index < widths.length; index++) sheet.setColumnWidth(index, widths[index] * 256);
    }

    private String modeText(String mode) {
        return "ONLINE".equals(mode) ? "线上" : "线下";
    }

    private String classTypeText(String classType) {
        return switch (classType == null ? "" : classType) {
            case "CLASS" -> "上课";
            case "SELF_STUDY" -> "自习";
            case "HOLIDAY" -> "休息";
            case "REST" -> "休息";
            default -> text(classType);
        };
    }

    private String weekday(int value) {
        return new String[]{"一", "二", "三", "四", "五", "六", "日"}[value - 1];
    }

    private String text(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    /** 工作簿共用样式，避免每个单元格重复创建样式对象。 */
    private static final class Styles {
        private final CellStyle title;
        private final CellStyle section;
        private final CellStyle header;
        private final CellStyle label;
        private final CellStyle body;
        private final CellStyle bodyWrap;
        private final CellStyle date;
        private final CellStyle empty;

        private Styles(Workbook workbook) {
            title = style(workbook, "173F36", IndexedColors.WHITE.getIndex(), true, 18, HorizontalAlignment.LEFT, false);
            section = style(workbook, "DDEAE5", IndexedColors.DARK_GREEN.getIndex(), true, 12, HorizontalAlignment.LEFT, false);
            header = style(workbook, "C96B3B", IndexedColors.WHITE.getIndex(), true, 11, HorizontalAlignment.CENTER, true);
            label = style(workbook, "EEF3EF", IndexedColors.DARK_GREEN.getIndex(), true, 10, HorizontalAlignment.LEFT, true);
            body = style(workbook, "FFFFFF", IndexedColors.BLACK.getIndex(), false, 10, HorizontalAlignment.LEFT, true);
            bodyWrap = style(workbook, "FFFFFF", IndexedColors.BLACK.getIndex(), false, 10, HorizontalAlignment.LEFT, true);
            bodyWrap.setWrapText(true);
            date = style(workbook, "FFFFFF", IndexedColors.BLACK.getIndex(), false, 10, HorizontalAlignment.LEFT, true);
            date.setDataFormat(workbook.createDataFormat().getFormat("yyyy-mm-dd"));
            empty = style(workbook, "F5F2E9", IndexedColors.GREY_50_PERCENT.getIndex(), false, 10, HorizontalAlignment.CENTER, false);
        }

        private static CellStyle style(Workbook workbook, String fillColor, short fontColor,
                                       boolean bold, int fontSize, HorizontalAlignment alignment,
                                       boolean bordered) {
            XSSFCellStyle style = (XSSFCellStyle) workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(bold);
            font.setFontHeightInPoints((short) fontSize);
            font.setColor(fontColor);
            style.setFont(font);
            style.setFillForegroundColor(new XSSFColor(
                    new java.awt.Color(Integer.parseInt(fillColor, 16)), new DefaultIndexedColorMap()));
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            style.setAlignment(alignment);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            if (bordered) {
                style.setBorderTop(BorderStyle.THIN);
                style.setBorderBottom(BorderStyle.THIN);
                style.setBorderLeft(BorderStyle.THIN);
                style.setBorderRight(BorderStyle.THIN);
                style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
                style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
                style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
                style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            }
            return style;
        }
    }
}
