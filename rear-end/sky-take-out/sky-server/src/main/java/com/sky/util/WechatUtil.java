package com.sky.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sky.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * 微信登录工具类
 * <p>
 * 通过微信临时 code 调用微信 API 换取 openid，用于用户端和骑手端微信一键登录。
 * </p>
 */
@Slf4j
@Component
public class WechatUtil {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${sky.wechat.appid:wx_dev_appid}")
    private String appId;

    @Value("${sky.wechat.secret:wx_dev_secret}")
    private String appSecret;

    public WechatUtil(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 通过微信临时 code 换取 openid（真实调用微信 API，无 mock 降级）
     *
     * @param code 小程序 wx.login() 获取的临时 code
     * @return 微信用户的 openid
     * @throws BusinessException 如果 API 调用失败或返回错误
     */
    public String getOpenid(String code) {
        String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + appId
                + "&secret=" + appSecret
                + "&js_code=" + code
                + "&grant_type=authorization_code";

        try {
            String responseBody = restTemplate.getForObject(url, String.class);
            log.info("微信 API 返回: {}", responseBody);

            @SuppressWarnings("unchecked")
            Map<String, Object> result = objectMapper.readValue(responseBody, Map.class);

            if (result.containsKey("openid")) {
                return (String) result.get("openid");
            }

            String errcode = String.valueOf(result.getOrDefault("errcode", "unknown"));
            String errmsg = (String) result.getOrDefault("errmsg", "未知错误");
            log.error("微信 API 返回错误: errcode={}, errmsg={}", errcode, errmsg);
            throw new BusinessException("微信登录失败: " + errmsg);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用微信 API 异常: {}", e.getMessage());
            throw new BusinessException("微信登录失败，无法获取用户身份");
        }
    }
}