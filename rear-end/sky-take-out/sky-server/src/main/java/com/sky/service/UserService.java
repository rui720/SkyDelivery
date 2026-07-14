package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.vo.user.*;

/**
 * 用户服务接口
 * <p>
 * 提供 C 端用户基础管理功能，包含用户分页查询和详情查询。
 * </p>
 */
public interface UserService extends IService<User> {

    Page<UserPageVO> queryPage(UserQueryDTO queryDTO);

    UserDetailVO getDetailById(Long id);
}
