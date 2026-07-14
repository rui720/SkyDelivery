package com.sky.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.User;
import com.sky.mapper.UserMapper;
import com.sky.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.vo.user.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;

/**
 * 用户服务实现
 * <p>
 * 实现 C 端用户基础管理，包含用户分页查询和详情查询。
 * </p>
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private OssImageService ossImageService;

    @Override
    public Page<UserPageVO> queryPage(UserQueryDTO queryDTO) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(queryDTO.getName())) {
            wrapper.like(User::getName, queryDTO.getName());
        }

        if (StrUtil.isNotBlank(queryDTO.getPhone())) {
            wrapper.like(User::getPhone, queryDTO.getPhone());
        }

        if (StrUtil.isNotBlank(queryDTO.getSex())) {
            wrapper.eq(User::getSex, queryDTO.getSex());
        }

        wrapper.orderByDesc(User::getCreateTime);

        Page<User> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        page = this.page(page, wrapper);

        Page<UserPageVO> dtoPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        dtoPage.setRecords(page.getRecords().stream().map(user -> {
            UserPageVO dto = new UserPageVO();
            BeanUtils.copyProperties(user, dto);
            dto.setAvatar(ossImageService.convertUrl(user.getAvatar()));
            return dto;
        }).toList());

        return dtoPage;
    }

    @Override
    public UserDetailVO getDetailById(Long id) {
        User user = this.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        UserDetailVO dto = new UserDetailVO();
        BeanUtils.copyProperties(user, dto);
        dto.setAvatar(ossImageService.convertUrl(user.getAvatar()));
        return dto;
    }
}
