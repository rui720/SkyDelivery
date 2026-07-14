package com.sky.controller.admin;

import com.sky.tool.Result;
import com.sky.util.OssUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/**
 * 管理端通用文件上传控制器
 * <p>
 * 提供文件上传至 OSS、替换图片、获取图片访问 URL 等功能。
 * </p>
 */
@RestController
@RequestMapping("/api/common")
@Slf4j
@Tag(name = "通用文件管理", description = "文件上传至 OSS、替换图片、获取图片访问 URL")
public class CommonController {

    private final OssUtil ossUtil;

    private static final Set<String> ALLOWED_DIRS = Set.of("dish", "setmeal", "avatar", "review");

    public CommonController(OssUtil ossUtil) {
        this.ossUtil = ossUtil;
    }

    /**
     * 上传图片到 OSS
     * <p>返回相对路径（如 dish/uuid.jpg），适合直接存入数据库。</p>
     *
     * @param file 上传的文件
     * @param dir  存放目录（dish/setmeal/avatar/review），默认 dish
     * @return 相对路径
     */
    @Operation(summary = "上传图片", description = "上传图片到 OSS，返回相对路径")
    @PostMapping("/upload")
    public Result<String> upload(
            MultipartFile file,
            @RequestParam(defaultValue = "dish") String dir) {
        log.info("文件上传：{}，目录：{}", file.getOriginalFilename(), dir);

        if (!ALLOWED_DIRS.contains(dir)) {
            return Result.error(400, "不允许的上传目录: " + dir);
        }

        try {
            String key = ossUtil.upload(file, dir + "/");
            log.info("文件上传成功，相对路径：{}", key);
            return Result.<String>success().data(key);
        } catch (Exception e) {
            log.error("文件上传失败：{}", e.getMessage());
            return Result.error(500, "上传失败：" + e.getMessage());
        }
    }

    /**
     * 替换图片（上传新图 + 自动删除旧图）
     * <p>用于编辑菜品/套餐/用户头像时，先上传新图，再删除 OSS 上的旧图。</p>
     *
     * @param file   新图片
     * @param dir    存放目录
     * @param oldKey 旧图片相对路径（从数据库取出传入，可为空）
     * @return 新图片相对路径
     */
    @Operation(summary = "替换图片", description = "上传新图并自动删除 OSS 上的旧图")
    @PostMapping("/upload/replace")
    public Result<String> uploadAndReplace(
            MultipartFile file,
            @RequestParam(defaultValue = "dish") String dir,
            @RequestParam(required = false) String oldKey) {
        log.info("替换图片：{}，目录：{}，旧文件：{}", file.getOriginalFilename(), dir, oldKey);

        if (!ALLOWED_DIRS.contains(dir)) {
            return Result.error(400, "不允许的上传目录: " + dir);
        }

        try {
            String newKey = ossUtil.uploadAndDeleteOld(file, dir + "/", oldKey);
            log.info("图片替换成功，新路径：{}", newKey);
            return Result.<String>success().data(newKey);
        } catch (Exception e) {
            log.error("图片替换失败：{}", e.getMessage());
            return Result.error(500, "替换失败：" + e.getMessage());
        }
    }

    /**
     * 获取图片的完整 OSS 访问 URL
     * <p>前端存储的是相对路径，通过此接口转为可访问的完整 URL。</p>
     *
     * @param key 相对路径（如 avatar/rider-default.png）
     * @return 完整 OSS URL
     */
    @Operation(summary = "获取图片访问 URL")
    @GetMapping("/image/url")
    public Result<String> getImageUrl(@RequestParam String key) {
        if (key == null || key.isEmpty()) {
            return Result.error(400, "图片路径不能为空");
        }
        String url = ossUtil.getObjectUrl(key);
        return Result.<String>success().data(url);
    }

    /**
     * 批量获取图片的完整 OSS 访问 URL
     *
     * @param keys 逗号分隔的相对路径列表
     * @return 逗号分隔的完整 URL 列表
     */
    @Operation(summary = "批量获取图片访问 URL")
    @GetMapping("/image/urls")
    public Result<String> getImageUrls(@RequestParam String keys) {
        if (keys == null || keys.isEmpty()) {
            return Result.error(400, "图片路径不能为空");
        }
        String urls = java.util.Arrays.stream(keys.split(","))
                .map(String::trim)
                .map(ossUtil::getObjectUrl)
                .collect(java.util.stream.Collectors.joining(","));
        return Result.<String>success().data(urls);
    }

    /**
     * 根据相对路径删除 OSS 上的图片
     *
     * @param key 相对路径
     * @return 操作结果
     */
    @Operation(summary = "删除 OSS 图片")
    @DeleteMapping("/image")
    public Result<String> deleteImage(@RequestParam String key) {
        try {
            ossUtil.deleteByKey(key);
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(500, "删除失败：" + e.getMessage());
        }
    }
}