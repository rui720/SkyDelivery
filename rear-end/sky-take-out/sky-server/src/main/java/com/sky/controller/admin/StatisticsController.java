package com.sky.controller.admin;

import com.sky.service.StatisticsService;
import com.sky.tool.Result;
import com.sky.vo.statistics.StatisticsResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * 数据统计控制器
 * <p>
 * 提供菜品销售统计和每日营业统计，支持按日期范围、分类等多维度查询。
 * </p>
 */
@RestController
@RequestMapping("/api/statistics")
@Tag(name = "数据统计", description = "菜品销售统计和每日营业统计")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @Operation(summary = "获取统计数据", description = "支持按日期范围、分类、关键词等多维度查询")
    @GetMapping("/data")
    public Result<StatisticsResultVO> getStatistics(
            @RequestParam(required = false, defaultValue = "single") String mode,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        StatisticsResultVO result = statisticsService.getStatistics(mode, startDate, endDate, type, categoryId, keyword);
        return Result.success(result);
    }
}