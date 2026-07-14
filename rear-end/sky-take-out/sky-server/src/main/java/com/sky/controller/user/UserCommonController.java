package com.sky.controller.user;

import com.sky.tool.Result;
import com.sky.util.OssUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户端通用控制器
 * <p>
 * 提供 C 端用户上传图片（评价图片、头像等）至 OSS 的功能。
 * 上传返回相对路径，可直接存入数据库。
 * </p>
 */
@RestController
@RequestMapping("/api/user/common")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "C端-通用文件上传", description = "用户上传评价图片、头像至 OSS")
public class UserCommonController {

    private final OssUtil ossUtil;

    /**
     * 上传评价图片或头像
     * <p>默认上传到 review/ 目录，返回相对路径供存入数据库。</p>
     *
     * @param file 上传的图片文件
     * @return 相对路径（如 review/uuid.jpg）
     */
    @Operation(summary = "上传图片", description = "上传评价图片或头像，返回相对路径")
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        try {
            String key = ossUtil.upload(file, "review/");
            log.info("用户上传文件成功，相对路径：{}", key);
            return Result.<String>success().data(key);
        } catch (Exception e) {
            log.error("文件上传失败：{}", e.getMessage());
            return Result.error(500, "上传失败");
        }
    }

    /**
     * 上传头像（用户/骑手修改头像）
     * <p>上传到 avatar/ 目录，自动替换旧头像。</p>
     *
     * @param file   新头像文件
     * @param oldKey 旧头像相对路径（可为空）
     * @return 新头像相对路径
     */
    @Operation(summary = "上传头像", description = "上传用户头像，自动替换旧头像")
    @PostMapping("/upload/avatar")
    public Result<String> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String oldKey) {
        try {
            String newKey = ossUtil.uploadAndDeleteOld(file, "avatar/", oldKey);
            log.info("用户头像上传成功：{}", newKey);
            return Result.<String>success().data(newKey);
        } catch (Exception e) {
            log.error("头像上传失败：{}", e.getMessage());
            return Result.error(500, "头像上传失败");
        }
    }
}