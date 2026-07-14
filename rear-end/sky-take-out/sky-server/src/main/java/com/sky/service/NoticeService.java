package com.sky.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.Notice;
import com.sky.vo.notice.NoticeVO;

import java.util.List;

/**
 * 公告服务接口
 * <p>
 * 提供系统公告的增删改查、发布状态管理及用户端活跃公告获取。
 * </p>
 */
public interface NoticeService extends IService<Notice> {
    List<NoticeVO> getNoticeList(Integer type, Integer status);

    void createNotice(Notice notice);

    void updateNotice(Notice notice);

    void updateNoticeStatus(Long noticeId, Integer status);

    List<NoticeVO> getActiveNotices(Integer type);
}
