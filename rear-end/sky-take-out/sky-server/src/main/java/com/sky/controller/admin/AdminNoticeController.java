package com.sky.controller.admin;

import com.sky.annotation.OperationLog;
import com.sky.entity.Notice;
import com.sky.service.NoticeService;
import com.sky.tool.Result;
import com.sky.vo.notice.NoticeVO;
import com.sky.websocket.OrderWebSocketHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端公告管理控制器
 * <p>
 * 提供系统公告的增删改查、发布/下架状态管理。
 * </p>
 */
@RestController
@RequestMapping("/api/admin/notice")
@RequiredArgsConstructor
@Tag(name = "公告管理", description = "系统公告增删改查、发布/下架状态管理")
public class AdminNoticeController {

    private final NoticeService noticeService;
    private final OrderWebSocketHandler webSocketHandler;

    @Operation(summary = "查询公告列表", description = "按类型和状态筛选")
    @GetMapping("/list")
    public Result<List<NoticeVO>> list(
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer status) {
        return Result.success(noticeService.getNoticeList(type, status));
    }

    @Operation(summary = "创建公告")
    @OperationLog("创建公告")
    @PostMapping
    public Result<String> create(@RequestBody Notice notice) {
        noticeService.createNotice(notice);
        webSocketHandler.sendNoticeChange("CREATE", buildNoticeMap(notice));
        return Result.success("创建成功");
    }

    @Operation(summary = "更新公告")
    @OperationLog("更新公告")
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Notice notice) {
        notice.setId(id);
        noticeService.updateNotice(notice);
        webSocketHandler.sendNoticeChange("UPDATE", buildNoticeMap(notice));
        return Result.success("更新成功");
    }

    @Operation(summary = "更新公告状态", description = "发布/下架公告")
    @OperationLog("更新公告状态")
    @PutMapping("/status/{id}")
    public Result<String> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> params) {
        noticeService.updateNoticeStatus(id, params.get("status"));
        Map<String, Object> info = new HashMap<>();
        info.put("id", id);
        info.put("status", params.get("status"));
        webSocketHandler.sendNoticeChange("STATUS_CHANGE", info);
        return Result.success("状态更新成功");
    }

    @Operation(summary = "删除公告")
    @OperationLog("删除公告")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        noticeService.removeById(id);
        Map<String, Object> info = new HashMap<>();
        info.put("id", id);
        webSocketHandler.sendNoticeChange("DELETE", info);
        return Result.success("删除成功");
    }

    private Map<String, Object> buildNoticeMap(Notice notice) {
        Map<String, Object> map = new HashMap<>();
        if (notice.getId() != null) map.put("id", notice.getId());
        if (notice.getTitle() != null) map.put("title", notice.getTitle());
        if (notice.getContent() != null) map.put("content", notice.getContent());
        if (notice.getType() != null) map.put("type", notice.getType());
        if (notice.getStatus() != null) map.put("status", notice.getStatus());
        return map;
    }
}