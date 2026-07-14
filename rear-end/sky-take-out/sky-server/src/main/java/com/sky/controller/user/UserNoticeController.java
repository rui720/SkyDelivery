package com.sky.controller.user;

import com.sky.service.NoticeService;
import com.sky.tool.Result;
import com.sky.vo.notice.NoticeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户端公告控制器
 * <p>
 * 提供 C 端用户查看活跃公告列表功能。
 * </p>
 */
@RestController
@RequestMapping("/api/user/notice")
@RequiredArgsConstructor
@Tag(name = "C端-公告", description = "查看活跃公告列表")
public class UserNoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "查询公告列表", description = "按类型筛选已发布的公告")
    @GetMapping("/list")
    public Result<List<NoticeVO>> list(@RequestParam(required = false) Integer type) {
        return Result.success(noticeService.getActiveNotices(type));
    }
}