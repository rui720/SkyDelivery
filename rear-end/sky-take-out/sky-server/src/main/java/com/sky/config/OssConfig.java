package com.sky.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云 OSS 对象存储配置类
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "sky.oss")
public class OssConfig {
    private String endpoint;
    private String bucketName;
    private String accessKeyId;
    private String accessKeySecret;

    public String buildObjectUrl(String key) {
        return "https://" + bucketName + "." + endpoint + "/" + key;
    }
}