package com.sky.service;

/**
 * OSS 图片服务接口
 * <p>
 * 提供将数据库中存储的相对路径（如 dish/uuid.jpg）转换为完整 OSS 访问 URL 的功能。
 * 各 Service 实现类在构建 VO 返回给前端时，应调用本服务转换 image/avatar 字段。
 * </p>
 */
public interface OssImageService {

    /**
     * 将 OSS 相对路径转换为完整可访问 URL
     *
     * @param relativePath 数据库中存储的相对路径（如 avatar/rider-default.png）
     * @return 完整 OSS URL（如 https://bucket.oss-cn.com/avatar/rider-default.png），若为 null 则返回 null
     */
    String convertUrl(String relativePath);
}