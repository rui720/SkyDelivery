package com.sky.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 支付宝支付配置类
 * <p>
 * 使用<strong>证书模式</strong>进行支付宝 API 调用及回调验签。
 * 可通过 enabled 开关控制是否真实调用支付宝接口。
 * </p>
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "sky.alipay")
public class AlipayConfig {

    /** 是否启用真实支付宝支付（false=模拟支付，直接返回成功） */
    private boolean enabled = true;

    /** 支付宝应用ID */
    private String appId;

    /** 商户应用私钥（签名用） */
    private String appPrivateKey;

    // ========== 证书配置（用于支付宝 API 调用及回调验签） ==========
    /** 应用公钥证书文件路径，如 classpath:cert/appCert.crt */
    private String appCertPath;
    /** 支付宝公钥证书文件路径 */
    private String alipayCertPath;
    /** 支付宝根证书文件路径 */
    private String alipayRootCertPath;

    /** 异步通知地址 */
    private String notifyUrl;
    /** 同步跳转地址 */
    private String returnUrl;
    /** 支付宝网关（沙箱环境：https://openapi-sandbox.dl.alipaydev.com/gateway.do） */
    private String gatewayUrl = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    /** 签名算法，默认 RSA2 */
    private String signType = "RSA2";
    /** 字符编码，默认 UTF-8 */
    private String charset = "UTF-8";
    /** 数据格式，默认 json */
    private String format = "json";
}