package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.entity.Notice;
import com.sky.mapper.NoticeMapper;
import com.sky.service.NoticeService;
import com.sky.vo.notice.NoticeVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;

/**
 * 公告服务实现
 * <p>
 * 实现系统公告的增删改查、发布/下架状态管理及用户端活跃公告获取。
 * </p>
 */
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {

    @Override
    public List<NoticeVO> getNoticeList(Integer type, Integer status) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .orderByDesc(Notice::getCreateTime);
        if (type != null) wrapper.eq(Notice::getType, type);
        if (status != null) wrapper.eq(Notice::getStatus, status);

        return this.list(wrapper).stream().map(n -> {
            NoticeVO vo = new NoticeVO();
            BeanUtils.copyProperties(n, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void createNotice(Notice notice) {
        notice.setCreateTime(LocalDateTime.now());
        notice.setUpdateTime(LocalDateTime.now());
        this.save(notice);
    }

    @Override
    public void updateNotice(Notice notice) {
        notice.setUpdateTime(LocalDateTime.now());
        this.updateById(notice);
    }

    @Override
    public void updateNoticeStatus(Long noticeId, Integer status) {
        Notice notice = this.getById(noticeId);
        if (notice == null) throw new BusinessException("公告不存在");
        notice.setStatus(status);
        notice.setUpdateTime(LocalDateTime.now());
        this.updateById(notice);
    }

    @Override
    public List<NoticeVO> getActiveNotices(Integer type) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .eq(Notice::getStatus, 1)
                .orderByDesc(Notice::getCreateTime);
        if (type != null) wrapper.eq(Notice::getType, type);

        return this.list(wrapper).stream().map(n -> {
            NoticeVO vo = new NoticeVO();
            BeanUtils.copyProperties(n, vo);
            return vo;
        }).collect(Collectors.toList());
    }
}
