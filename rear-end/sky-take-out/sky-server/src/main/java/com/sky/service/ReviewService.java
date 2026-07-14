package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.Review;
import com.sky.vo.review.ReviewVO;

import java.util.List;

/**
 * 评价服务接口
 * <p>
 * 提供订单评价的提交、查看、回复等功能，支持管理端和用户端两种视角。
 * </p>
 */
public interface ReviewService extends IService<Review> {
    Page<ReviewVO> getReviewList(Long dishId, Long orderId, Integer rating, Boolean hasReply, Integer page, Integer size);

    List<ReviewVO> getReviewListByUser(Long userId, Long dishId, Long orderId);

    ReviewVO getReviewById(Long id);

    void replyReview(Long reviewId, String reply);

    void submitReview(Long userId, Long orderId, Long dishId, Integer rating, String content, String images);

    void updateReview(Long reviewId, Long userId, Integer rating, String content, String images);
}
