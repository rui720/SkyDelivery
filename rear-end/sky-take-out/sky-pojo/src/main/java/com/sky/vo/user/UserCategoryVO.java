package com.sky.vo.user;

import lombok.Data;

/**
 * 用户端分类响应 VO
 * <p>
 * C 端菜单展示时使用的精简分类信息。
 * </p>
 */
@Data
public class UserCategoryVO {
    private Long id;
    private String name;
    private Integer type;
    private Integer sort;
}
