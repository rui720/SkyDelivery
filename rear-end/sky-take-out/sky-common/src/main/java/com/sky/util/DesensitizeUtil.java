package com.sky.util;


/**
 * 脱敏工具类
 * <p>
 * 提供手机号、姓名等敏感信息的脱敏处理，用于日志打印和数据展示。
 * </p>
 */
public class DesensitizeUtil {

    //手机号脱敏
    public static String phone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    //姓名脱敏
    public static String name(String name) {
        if (name == null || name.isEmpty()) { //name.isEmpty()是判断字符串是否为空字符串
            return name;
        }
        if (name.length() == 1) {
            return name;
        }
        if (name.length() == 2) {
            return name.charAt(0) + "*";
        }
        return name.charAt(0) + "*".repeat(name.length() - 2) + name.charAt(name.length() - 1);
    }

    //地址脱敏
    public static String address(String address) {
        if (address == null || address.length() <= 6) {
            return address;
        }
        return address.substring(0, 3) + "****" + address.substring(address.length() - 3);
    }
}
