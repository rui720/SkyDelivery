package com.sky.service.impl;

import com.sky.service.OssImageService;
import com.sky.util.OssUtil;
import org.springframework.stereotype.Service;

/**
 * OSS 图片服务实现
 * <p>
 * 基于 {@link OssUtil} 实现，将数据库中存储的相对路径转换为完整 OSS 访问 URL。
 * </p>
 */
@Service
public class OssImageServiceImpl implements OssImageService {

    private final OssUtil ossUtil;

    public OssImageServiceImpl(OssUtil ossUtil) {
        this.ossUtil = ossUtil;
    }

    @Override
    public String convertUrl(String relativePath) {
        return ossUtil.getObjectUrl(relativePath);
    }
}