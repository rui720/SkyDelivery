package com.sky.vo.user;

import lombok.Data;

/**
 * 用户地址响应 VO
 * <p>
 * C 端用户地址簿中单个地址的完整信息，包含省市区名称和经纬度。
 * </p>
 */
@Data
public class UserAddressVO {
    private Long id;
    private Long userId;
    private String consignee;
    private String phone;
    private String sex;
    private String provinceName;
    private String cityName;
    private String districtName;
    private String detail;
    private String label;
    private Integer isDefault;
    private Double longitude;
    private Double latitude;
}
