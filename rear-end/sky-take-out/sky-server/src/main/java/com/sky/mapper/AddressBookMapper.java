package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.AddressBook;
import org.apache.ibatis.annotations.Mapper;

/**
 * 地址簿 Mapper 接口
 * <p>
 * 提供用户收货地址数据访问，继承 MyBatis-Plus BaseMapper 实现通用 CRUD。
 * </p>
 */
@Mapper
public interface AddressBookMapper extends BaseMapper<AddressBook> {
}
