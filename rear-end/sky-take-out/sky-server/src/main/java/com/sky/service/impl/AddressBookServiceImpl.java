package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.entity.AddressBook;
import com.sky.mapper.AddressBookMapper;
import com.sky.service.AddressBookService;
import com.sky.vo.user.UserAddressDTO;
import com.sky.vo.user.UserAddressVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;

/**
 * 地址簿服务实现
 * <p>
 * 实现用户收货地址的增删改查、设置默认地址等功能。
 * </p>
 */
@Service
public class AddressBookServiceImpl extends ServiceImpl<AddressBookMapper, AddressBook> implements AddressBookService {

    @Override
    public List<UserAddressVO> getListByUserId(Long userId) {
        LambdaQueryWrapper<AddressBook> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AddressBook::getUserId, userId)
                .orderByDesc(AddressBook::getIsDefault)
                .orderByDesc(AddressBook::getId);
        List<AddressBook> list = this.list(wrapper);
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public UserAddressVO getDefaultAddress(Long userId) {
        LambdaQueryWrapper<AddressBook> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AddressBook::getUserId, userId)
                .eq(AddressBook::getIsDefault, 1);
        AddressBook address = this.getOne(wrapper, false);
        return address != null ? toVO(address) : null;
    }

    @Override
    public UserAddressVO getById(Long id, Long userId) {
        AddressBook address = super.getById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在");
        }
        return toVO(address);
    }

    @Override
    @Transactional
    public void addAddress(UserAddressDTO dto, Long userId) {
        AddressBook address = new AddressBook();
        BeanUtils.copyProperties(dto, address);
        address.setUserId(userId);
        if (address.getIsDefault() == null) {
            address.setIsDefault(0);
        }
        if (address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        this.save(address);
    }

    @Override
    @Transactional
    public void updateAddress(UserAddressDTO dto, Long userId) {
        AddressBook address = super.getById(dto.getId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在");
        }
        BeanUtils.copyProperties(dto, address);
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        this.updateById(address);
    }

    @Override
    @Transactional
    public void deleteAddress(Long id, Long userId) {
        AddressBook address = super.getById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在");
        }
        this.removeById(id);
    }

    @Override
    @Transactional
    public void setDefault(Long id, Long userId) {
        AddressBook address = super.getById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在");
        }
        clearDefault(userId);
        address.setIsDefault(1);
        this.updateById(address);
    }

    private void clearDefault(Long userId) {
        LambdaQueryWrapper<AddressBook> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AddressBook::getUserId, userId)
                .eq(AddressBook::getIsDefault, 1);
        List<AddressBook> defaults = this.list(wrapper);
        defaults.forEach(a -> {
            a.setIsDefault(0);
            this.updateById(a);
        });
    }

    private UserAddressVO toVO(AddressBook address) {
        UserAddressVO vo = new UserAddressVO();
        BeanUtils.copyProperties(address, vo);
        return vo;
    }
}
