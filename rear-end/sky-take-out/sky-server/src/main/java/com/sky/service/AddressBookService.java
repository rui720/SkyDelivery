package com.sky.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.AddressBook;
import com.sky.vo.user.UserAddressDTO;
import com.sky.vo.user.UserAddressVO;

import java.util.List;

/**
 * 地址簿服务接口
 * <p>
 * 提供用户收货地址管理：增删改查、设置默认地址。
 * </p>
 */
public interface AddressBookService extends IService<AddressBook> {

    List<UserAddressVO> getListByUserId(Long userId);

    UserAddressVO getDefaultAddress(Long userId);

    UserAddressVO getById(Long id, Long userId);

    void addAddress(UserAddressDTO dto, Long userId);

    void updateAddress(UserAddressDTO dto, Long userId);

    void deleteAddress(Long id, Long userId);

    void setDefault(Long id, Long userId);
}
