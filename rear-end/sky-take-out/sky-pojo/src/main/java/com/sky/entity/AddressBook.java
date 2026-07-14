package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 地址簿实体类
 * <p>
 * 用户收货地址管理，支持省市区三级联动编码，包含详细地址、经纬度坐标、
 * 联系人信息等。isDefault 标记是否为默认地址。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("address_book")
public class AddressBook {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "收货人不能为空")
    @Size(max = 50, message = "收货人长度不能超过50")
    private String consignee;

    @NotNull(message = "手机号不能为空")
    @Size(max = 20, message = "手机号长度不能超过20")
    private String phone;

    @Size(max = 10, message = "性别长度不能超过10")
    private String sex;

    @Size(max = 20, message = "省编码长度不能超过20")
    private String provinceCode;

    @Size(max = 50, message = "省名称长度不能超过50")
    private String provinceName;

    @Size(max = 20, message = "市编码长度不能超过20")
    private String cityCode;

    @Size(max = 50, message = "市名称长度不能超过50")
    private String cityName;

    @Size(max = 20, message = "区编码长度不能超过20")
    private String districtCode;

    @Size(max = 50, message = "区名称长度不能超过50")
    private String districtName;

    @Size(max = 200, message = "详细地址长度不能超过200")
    private String detail;

    @Size(max = 20, message = "标签长度不能超过20")
    private String label;

    private Integer isDefault;

    @Digits(integer = 3, fraction = 7, message = "经度格式不正确")
    private Double longitude;

    @Digits(integer = 3, fraction = 7, message = "纬度格式不正确")
    private Double latitude;
}