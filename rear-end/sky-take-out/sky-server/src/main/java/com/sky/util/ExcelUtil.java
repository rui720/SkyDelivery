package com.sky.util;

import com.sky.entity.Employee;
import com.sky.entity.Rider;
import com.sky.vo.order.OrderRecordVO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Excel 导入导出工具类
 * <p>
 * 基于 Apache POI 实现通用的 Excel 读写功能。
 * 支持将数据导出为 .xlsx 文件，也支持从 .xlsx 导入数据。
 * </p>
 */
@Component
public class ExcelUtil {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== 导出 ====================

    /**
     * 导出员工列表到 Excel
     */
    public byte[] exportEmployees(List<Employee> list) {
        String[] headers = {"ID", "用户名", "姓名", "手机号", "性别", "角色", "状态", "创建时间"};
        String[][] data = list.stream().map(e -> new String[]{
                String.valueOf(e.getId()),
                e.getUsername(),
                e.getName(),
                e.getPhone(),
                e.getSex() != null ? e.getSex() : "",
                e.getRole() != null && e.getRole() == 0 ? "超级管理员" : e.getRole() == 1 ? "管理员" : "普通员工",
                e.getStatus() != null && e.getStatus() == 1 ? "启用" : "禁用",
                e.getCreateTime() != null ? e.getCreateTime().format(DT_FMT) : ""
        }).toArray(String[][]::new);
        return buildExcel("员工管理", headers, data);
    }

    /**
     * 导出骑手列表到 Excel
     */
    public byte[] exportRiders(List<Rider> list) {
        String[] headers = {"ID", "用户名", "姓名", "手机号", "性别", "状态", "注册时间"};
        String[][] data = list.stream().map(r -> new String[]{
                String.valueOf(r.getId()),
                r.getUsername(),
                r.getName(),
                r.getPhone(),
                r.getSex() != null ? r.getSex() : "",
                r.getStatus() != null ? (r.getStatus() == 1 ? "空闲" : r.getStatus() == 2 ? "配送中" : "离线") : "未知",
                r.getCreateTime() != null ? r.getCreateTime().format(DT_FMT) : ""
        }).toArray(String[][]::new);
        return buildExcel("骑手管理", headers, data);
    }

    /**
     * 导出订单记录到 Excel
     */
    public byte[] exportOrders(List<OrderRecordVO> list) {
        String[] headers = {"订单号", "用户", "手机号", "商品金额", "配送费", "优惠", "实付", "状态", "下单时间"};
        String[][] data = list.stream().map(o -> new String[]{
                o.getOrderNo(),
                o.getUserName(),
                o.getUserPhone(),
                o.getDishesAmount() != null ? "¥" + o.getDishesAmount() : "",
                o.getDeliveryFee() != null ? "¥" + o.getDeliveryFee() : "",
                o.getDiscountAmount() != null && o.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0 ? "-¥" + o.getDiscountAmount() : "",
                o.getTotalAmount() != null ? "¥" + o.getTotalAmount() : "",
                String.valueOf(o.getStatus()),
                o.getOrderTime() != null ? o.getOrderTime().format(DT_FMT) : ""
        }).toArray(String[][]::new);
        return buildExcel("订单记录", headers, data);
    }

    /**
     * 构建 Excel 工作簿
     */
    private byte[] buildExcel(String sheetName, String[] headers, String[][] data) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(sheetName);

            // 表头样式
            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setFont(createFont(wb, true, (short) 14));
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            // 数据样式
            CellStyle dataStyle = wb.createCellStyle();
            dataStyle.setFont(createFont(wb, false, (short) 12));
            dataStyle.setAlignment(HorizontalAlignment.CENTER);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            dataStyle.setBorderBottom(BorderStyle.THIN);

            // 写表头
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // 写数据
            for (int i = 0; i < data.length; i++) {
                Row row = sheet.createRow(i + 1);
                for (int j = 0; j < data[i].length; j++) {
                    Cell cell = row.createCell(j);
                    cell.setCellValue(data[i][j]);
                    cell.setCellStyle(dataStyle);
                }
            }

            // 自适应列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    private Font createFont(Workbook wb, boolean bold, short height) {
        Font font = wb.createFont();
        font.setBold(bold);
        font.setFontHeightInPoints(height);
        font.setColor(bold ? IndexedColors.WHITE.getIndex() : IndexedColors.BLACK.getIndex());
        return font;
    }

    // ==================== 导入 ====================

    /**
     * 从 Excel 输入流中读取数据，返回 String[][]（每行一个数组）
     * 第一行为表头，从第二行开始为数据
     */
    public List<String[]> readExcel(InputStream in) {
        List<String[]> rows = new ArrayList<>();
        try (Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String[] cells = new String[row.getLastCellNum()];
                for (int j = 0; j < row.getLastCellNum(); j++) {
                    Cell cell = row.getCell(j);
                    cells[j] = getCellValue(cell);
                }
                rows.add(cells);
            }
        } catch (Exception e) {
            throw new RuntimeException("读取Excel失败", e);
        }
        return rows;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> {
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val) && !Double.isInfinite(val)) {
                    yield String.valueOf((long) val);
                }
                yield String.valueOf(val);
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
    }
}
