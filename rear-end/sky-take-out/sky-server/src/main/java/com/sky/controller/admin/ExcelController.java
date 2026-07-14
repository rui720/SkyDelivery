package com.sky.controller.admin;

import com.sky.entity.Employee;
import com.sky.entity.Rider;
import com.sky.service.EmployeeService;
import com.sky.service.RiderService;
import com.sky.tool.Result;
import com.sky.util.ExcelUtil;
import com.sky.vo.order.OrderRecordVO;
import com.sky.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 通用导入导出控制器
 * <p>
 * 提供员工、骑手、订单等数据的 Excel 导入导出功能。
 * </p>
 */
@RestController
@RequestMapping("/api/common/excel")
@RequiredArgsConstructor
@Tag(name = "导入导出", description = "Excel 导入导出：员工、骑手、订单")
public class ExcelController {

    private final ExcelUtil excelUtil;
    private final EmployeeService employeeService;
    private final RiderService riderService;
    private final OrderService orderService;

    // ==================== 导出 ====================

    @Operation(summary = "导出员工数据")
    @GetMapping("/export/employees")
    public ResponseEntity<byte[]> exportEmployees() {
        List<Employee> list = employeeService.list();
        byte[] data = excelUtil.exportEmployees(list);
        return toResponse(data, "员工数据.xlsx");
    }

    @Operation(summary = "导出骑手数据")
    @GetMapping("/export/riders")
    public ResponseEntity<byte[]> exportRiders() {
        List<Rider> list = riderService.list();
        byte[] data = excelUtil.exportRiders(list);
        return toResponse(data, "骑手数据.xlsx");
    }

    @Operation(summary = "导出订单记录")
    @GetMapping("/export/orders")
    public ResponseEntity<byte[]> exportOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10000") Integer pageSize) {
        var pageInfo = orderService.getOrderListWithDetails(page, pageSize, null, null, null, false, null);
        List<OrderRecordVO> list = pageInfo.getList().stream()
                .map(o -> {
                    OrderRecordVO vo = new OrderRecordVO();
                    vo.setOrderNo(o.getOrderNo());
                    vo.setUserName(o.getUserName());
                    vo.setUserPhone(o.getUserPhone());
                    vo.setTotalAmount(o.getTotalAmount());
                    vo.setDishesAmount(o.getDishesAmount());
                    vo.setDeliveryFee(o.getDeliveryFee());
                    vo.setDiscountAmount(o.getDiscountAmount());
                    vo.setStatus(o.getStatus());
                    vo.setOrderTime(o.getOrderTime());
                    return vo;
                }).toList();
        byte[] data = excelUtil.exportOrders(list);
        return toResponse(data, "订单记录.xlsx");
    }

    // ==================== 导入 ====================

    @Operation(summary = "导入员工数据", description = "通过 Excel 批量导入/更新员工，已存在的用户名则更新")
    @PostMapping("/import/employees")
    public Result<String> importEmployees(@RequestParam("file") MultipartFile file) {
        try {
            List<String[]> rows = excelUtil.readExcel(file.getInputStream());
            int count = 0;
            for (String[] row : rows) {
                if (row.length < 4) continue;
                String username = row[1];
                String name = row[2];
                String phone = row[3];
                if (username.isEmpty() || name.isEmpty()) continue;
                employeeService.saveOrUpdateByExcel(username, name, phone,
                        row.length > 4 ? row[4] : "",
                        row.length > 5 ? row[5] : "");
                count++;
            }
            return Result.success("成功导入 " + count + " 条员工数据");
        } catch (Exception e) {
            return Result.error("导入失败：" + e.getMessage());
        }
    }

    @Operation(summary = "导入骑手数据", description = "通过 Excel 批量导入/更新骑手，已存在的用户名则更新")
    @PostMapping("/import/riders")
    public Result<String> importRiders(@RequestParam("file") MultipartFile file) {
        try {
            List<String[]> rows = excelUtil.readExcel(file.getInputStream());
            int count = 0;
            for (String[] row : rows) {
                if (row.length < 4) continue;
                String username = row[1];
                String name = row[2];
                String phone = row[3];
                if (username.isEmpty() || name.isEmpty()) continue;
                riderService.saveOrUpdateByExcel(username, name, phone,
                        row.length > 4 ? row[4] : "");
                count++;
            }
            return Result.success("成功导入 " + count + " 条骑手数据");
        } catch (Exception e) {
            return Result.error("导入失败：" + e.getMessage());
        }
    }

    // ==================== 工具 ====================

    private ResponseEntity<byte[]> toResponse(byte[] data, String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + encoded)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(data);
    }
}
