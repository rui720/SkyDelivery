package com.sky.util;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.teaopenapi.models.Config;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 阿里云短信工具类
 * <p>
 * 通过 {@code sky.sms.enabled} 控制是否真实调用 API：
 * <ul>
 *   <li>{@code enabled: true} — 调用阿里云 API 发送真实短信</li>
 *   <li>{@code enabled: false} — 仅打印验证码到控制台（开发调试用）</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
public class SmsUtil {

    @Value("${sky.sms.enabled:false}")
    private boolean enabled;

    @Value("${sky.sms.access-key-id:}")
    private String accessKeyId;

    @Value("${sky.sms.access-key-secret:}")
    private String accessKeySecret;

    @Value("${sky.sms.sign-name:苍穹外卖}")
    private String signName;

    @Value("${sky.sms.template-code:}")
    private String templateCode;

    public boolean sendVerificationCode(String phone, String code) {
        // 未启用 → 直接打印验证码到日志
        if (!enabled) {
            log.warn("【模拟验证码】phone={}, code={}", phone, code);
            return true;
        }

        // 已启用 → 真实调用阿里云 API
        try {
            Config config = new Config();
            config.setAccessKeyId(accessKeyId);
            config.setAccessKeySecret(accessKeySecret);
            config.setEndpoint("dysmsapi.aliyuncs.com");
            Client client = new Client(config);

            SendSmsRequest request = new SendSmsRequest();
            request.setPhoneNumbers(phone);
            request.setSignName(signName);
            request.setTemplateCode(templateCode);
            request.setTemplateParam("{\"code\":\"" + code + "\"}");

            SendSmsResponse response = client.sendSms(request);
            if ("OK".equals(response.getBody().getCode())) {
                log.info("短信发送成功: phone={}", phone);
                return true;
            } else {
                log.error("短信发送失败: phone={}, code={}, message={}",
                        phone, response.getBody().getCode(), response.getBody().getMessage());
                return false;
            }
        } catch (Exception e) {
            log.error("短信发送异常: {}", e.getMessage());
            return false;
        }
    }
}