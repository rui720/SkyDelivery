package com.sky.vo.user;

import lombok.Data;

/**
 * 用户地址新增/编辑请求 DTO
 * <p>
 * 新增和编辑收货地址时使用的请求体，包含省市区编码和详细地址。
 * </p>
 */
@Data
public class UserAddressDTO {
    private Long id;
    private String consignee;
    private String phone;
    private String sex;
    private String provinceCode;
    private String provinceName;
    private String cityCode;
    private String cityName;
    private String districtCode;
    private String districtName;
    private String detail;
    private String label;
    private Integer isDefault;
    private Double longitude;
    private Double latitude;
}
