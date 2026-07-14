package com.sky.util;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.sky.config.OssConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Date;
import java.util.UUID;

/**
 * 阿里云 OSS 文件操作工具类
 * <p>
 * 提供文件上传、删除、URL 生成等全套 OSS 操作。
 * <ul>
 *   <li>upload() 返回<strong>相对路径</strong>（如 dish/uuid.jpg），适合直接存入数据库</li>
 *   <li>getObjectUrl() 将相对路径转为完整 OSS 访问 URL</li>
 *   <li>deleteByKey() / deleteFile() 支持按相对路径或完整 URL 删除</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
public class OssUtil {

    private final OssConfig ossConfig;

    public OssUtil(OssConfig ossConfig) {
        this.ossConfig = ossConfig;
    }

    /**
     * 上传文件到 OSS，返回<strong>相对路径</strong>（适合存入数据库）
     * <p>示例：upload(file, "dish/") → "dish/a1b2c3d4.jpg"</p>
     *
     * @param file      上传的文件
     * @param directory OSS 目录，例如 "dish/"、"avatar/"（末尾带 /）
     * @return 相对路径，如 "dish/uuid.jpg"
     */
    public String upload(MultipartFile file, String directory) {
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        // 生成唯一文件名：目录/UUID.扩展名
        String key = directory + UUID.randomUUID() + extension;

        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(
                    ossConfig.getEndpoint(),
                    ossConfig.getAccessKeyId(),
                    ossConfig.getAccessKeySecret()
            );

            InputStream inputStream = file.getInputStream();
            ossClient.putObject(ossConfig.getBucketName(), key, inputStream);

            log.info("OSS上传成功, 相对路径: {}", key);
            return key;
        } catch (IOException e) {
            log.error("OSS上传失败: {}", e.getMessage());
            throw new RuntimeException("文件上传失败", e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 上传原始字节数据到 OSS（用于程序生成的图片，如套餐组合图）
     *
     * @param data 字节数据
     * @param key  文件相对路径（如 "setmeal/auto_xxx.png"）
     * @return 文件相对路径
     */
    public String uploadBytes(byte[] data, String key) {
        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(
                    ossConfig.getEndpoint(),
                    ossConfig.getAccessKeyId(),
                    ossConfig.getAccessKeySecret()
            );
            ossClient.putObject(ossConfig.getBucketName(), key, new ByteArrayInputStream(data));
            log.info("OSS字节上传成功, 相对路径: {}", key);
            return key;
        } catch (Exception e) {
            log.error("OSS字节上传失败: {}", e.getMessage());
            throw new RuntimeException("文件上传失败", e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 从 OSS 下载文件内容为字节数组（使用 OSS SDK 直接下载，避免签名 URL 问题）
     *
     * @param key 文件相对路径，如 "dish/uuid.jpg"
     * @return 文件的字节数据，下载失败返回 null
     */
    public byte[] downloadBytes(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(
                    ossConfig.getEndpoint(),
                    ossConfig.getAccessKeyId(),
                    ossConfig.getAccessKeySecret()
            );
            com.aliyun.oss.model.OSSObject ossObject = ossClient.getObject(ossConfig.getBucketName(), key);
            try (InputStream in = ossObject.getObjectContent()) {
                return in.readAllBytes();
            }
        } catch (Exception e) {
            log.warn("OSS下载失败: {}, {}", key, e.getMessage());
            return null;
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 上传文件并删除旧文件（原子操作：先上传新文件，成功后再删旧的）
     *
     * @param file      新文件
     * @param directory 存放目录
     * @param oldKey    旧文件相对路径（为 null 则不删除）
     * @return 新文件相对路径
     */
    public String uploadAndDeleteOld(MultipartFile file, String directory, String oldKey) {
        String newKey = upload(file, directory);
        if (oldKey != null && !oldKey.isEmpty()) {
            try {
                deleteByKey(oldKey);
            } catch (Exception e) {
                log.warn("删除旧文件失败(不影响新文件): {}", oldKey, e);
            }
        }
        return newKey;
    }

    /**
     * 获取文件的带签名 OSS 访问 URL（私有 Bucket 需使用签名 URL）
     * <p>示例：getObjectUrl("dish/yxrs.png")
     * → "https://take-out-002.oss-cn-qingdao.aliyuncs.com/dish/yxrs.png?Expires=1781509260&OSSAccessKeyId=xxx&Signature=xxx"</p>
     *
     * @param key 相对路径
     * @return 完整可访问的签名 URL，若 key 为 null 则返回 null
     */
    public String getObjectUrl(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        // 如果已经是完整 URL，直接返回
        if (key.startsWith("http://") || key.startsWith("https://")) {
            return key;
        }

        // 生成签名 URL（有效期为 1 小时）
        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(
                    ossConfig.getEndpoint(),
                    ossConfig.getAccessKeyId(),
                    ossConfig.getAccessKeySecret()
            );

            Date expiration = new Date(System.currentTimeMillis() + 3600 * 1000);
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                    ossConfig.getBucketName(), key);
            request.setExpiration(expiration);
            URL signedUrl = ossClient.generatePresignedUrl(request);
            return signedUrl.toString();
        } catch (Exception e) {
            log.error("生成签名URL失败: {}", e.getMessage());
            // 降级：返回原始拼接 URL
            return ossConfig.buildObjectUrl(key);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 根据相对路径删除文件
     *
     * @param key 相对路径，如 "dish/uuid.jpg"
     */
    public void deleteByKey(String key) {
        if (key == null || key.isEmpty()) {
            return;
        }

        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(
                    ossConfig.getEndpoint(),
                    ossConfig.getAccessKeyId(),
                    ossConfig.getAccessKeySecret()
            );
            ossClient.deleteObject(ossConfig.getBucketName(), key);
            log.info("OSS删除成功: {}", key);
        } catch (Exception e) {
            log.error("OSS删除失败: {}", key, e);
            throw new RuntimeException("文件删除失败: " + key, e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 根据完整 URL 删除文件（兼容旧版调用方）
     *
     * @param fileUrl 完整 OSS URL
     */
    public void deleteFile(String fileUrl) {
        String key = getKeyFromUrl(fileUrl);
        if (key == null) {
            log.warn("无法从URL中提取key, 跳过删除: {}", fileUrl);
            return;
        }
        deleteByKey(key);
    }

    /**
     * 从完整 OSS URL 中提取相对路径（同时去除签名参数）
     * <p>示例：getKeyFromUrl("https://bucket.oss-cn.com/avatar/1.jpg?Expires=...&Signature=...")
     * → "avatar/1.jpg"</p>
     *
     * @param fileUrl 完整 OSS URL
     * @return 相对路径，无法解析时返回 null
     */
    public String getKeyFromUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return null;
        }
        // 先去除查询参数（?Expires=...&Signature=...）
        int queryIdx = fileUrl.indexOf('?');
        String urlWithoutQuery = (queryIdx > 0) ? fileUrl.substring(0, queryIdx) : fileUrl;

        String prefix = ossConfig.buildObjectUrl("");
        if (urlWithoutQuery.startsWith(prefix)) {
            return urlWithoutQuery.substring(prefix.length());
        }
        // 如果 URL 格式不匹配，可能 endpoint 格式有差异，尝试从最后一级域名后提取
        // 匹配模式：https://*/key
        int idx = urlWithoutQuery.indexOf(".com/");
        if (idx > 0) {
            return urlWithoutQuery.substring(idx + 5);
        }
        idx = urlWithoutQuery.indexOf(".cn/");
        if (idx > 0) {
            return urlWithoutQuery.substring(idx + 4);
        }
        return null;
    }
}