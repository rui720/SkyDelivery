package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.entity.OrderDetail;
import com.sky.entity.Review;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.ReviewMapper;
import com.sky.service.ReviewService;
import com.sky.vo.review.OrderDishItem;
import com.sky.vo.review.ReviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;

/**
 * 评价服务实现
 * <p>
 * 实现订单评价的提交、查看、回复等功能，支持管理端和用户端两种视角。
 * </p>
 */
@Service
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private OssImageService ossImageService;

    @Override
    public Page<ReviewVO> getReviewList(Long dishId, Long orderId, Integer rating, Boolean hasReply, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        Page<ReviewVO> pageParam = new Page<>(page, size);
        List<ReviewVO> list = reviewMapper.selectReviewListByPage(pageParam, dishId, orderId, rating, hasReply);
        fillOrderDishes(list);
        pageParam.setRecords(list);
        return pageParam;
    }

    @Override
    public List<ReviewVO> getReviewListByUser(Long userId, Long dishId, Long orderId) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Review::getUserId, userId);
        if (dishId != null) wrapper.eq(Review::getDishId, dishId);
        if (orderId != null) wrapper.eq(Review::getOrderId, orderId);
        wrapper.orderByDesc(Review::getCreateTime);
        List<Review> reviews = reviewMapper.selectList(wrapper);

        List<ReviewVO> list = reviews.stream().map(r -> {
            ReviewVO vo = new ReviewVO();
            vo.setId(r.getId());
            vo.setOrderId(r.getOrderId());
            vo.setUserId(r.getUserId());
            vo.setDishId(r.getDishId());
            vo.setSetmealId(r.getSetmealId());
            vo.setRating(r.getRating());
            vo.setContent(r.getContent());
            vo.setImages(r.getImages());
            vo.setReply(r.getReply());
            vo.setReplyTime(r.getReplyTime());
            vo.setCreateTime(r.getCreateTime());
            return vo;
        }).collect(Collectors.toList());

        convertReviewImages(list);
        fillOrderDishes(list);
        return list;
    }

    @Override
    public ReviewVO getReviewById(Long id) {
        ReviewVO vo = reviewMapper.selectReviewById(id);
        if (vo != null) {
            convertReviewImages(List.of(vo));
            fillOrderDishes(List.of(vo));
        }
        return vo;
    }

    @Override
    public void replyReview(Long reviewId, String reply) {
        Review review = this.getById(reviewId);
        if (review == null) throw new BusinessException("评价不存在");
        review.setReply(reply);
        review.setReplyTime(LocalDateTime.now());
        this.updateById(review);
    }

    @Override
    public void submitReview(Long userId, Long orderId, Long dishId, Integer rating, String content, String images) {
        LambdaQueryWrapper<Review> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(Review::getUserId, userId);
        checkWrapper.eq(Review::getOrderId, orderId);
        if (dishId != null) {
            checkWrapper.eq(Review::getDishId, dishId);
        } else {
            checkWrapper.isNull(Review::getDishId);
        }
        if (this.count(checkWrapper) > 0) {
            throw new BusinessException("您已评价过该订单中的此菜品，不可重复评价");
        }

        Review review = new Review();
        review.setUserId(userId);
        review.setOrderId(orderId);
        review.setDishId(dishId);
        review.setRating(rating);
        review.setContent(content);
        review.setImages(images);
        review.setCreateTime(LocalDateTime.now());
        this.save(review);
    }

    @Override
    public void updateReview(Long reviewId, Long userId, Integer rating, String content, String images) {
        Review review = this.getById(reviewId);
        if (review == null) {
            throw new BusinessException("评价不存在");
        }
        if (!review.getUserId().equals(userId)) {
            throw new BusinessException("无权修改他人的评价");
        }
        if (review.getReply() != null && !review.getReply().isEmpty()) {
            throw new BusinessException("商家已回复，无法修改评价");
        }
        review.setRating(rating);
        review.setContent(content);
        review.setImages(images);
        this.updateById(review);
    }

    private void fillOrderDishes(List<ReviewVO> list) {
        if (list == null || list.isEmpty()) return;

        List<Long> orderIds = list.stream()
                .map(ReviewVO::getOrderId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

        if (orderIds.isEmpty()) return;

        LambdaQueryWrapper<OrderDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(OrderDetail::getOrderId, orderIds);
        List<OrderDetail> allDetails = orderDetailMapper.selectList(wrapper);

        Map<Long, List<OrderDetail>> detailMap = allDetails.stream()
                .collect(Collectors.groupingBy(OrderDetail::getOrderId));

        for (ReviewVO vo : list) {
            if (vo.getOrderId() != null && detailMap.containsKey(vo.getOrderId())) {
                List<OrderDishItem> dishes = detailMap.get(vo.getOrderId()).stream().map(od -> {
                    OrderDishItem item = new OrderDishItem();
                    item.setName(od.getName());
                    item.setNumber(od.getNumber());
                    item.setAmount(od.getAmount());
                    return item;
                }).collect(Collectors.toList());
                vo.setOrderDishes(dishes);
            }
        }
    }

    /**
     * 转换评价图片路径：支持逗号分隔的多个图片路径
     */
    private void convertReviewImages(List<ReviewVO> list) {
        for (ReviewVO vo : list) {
            if (vo.getImages() != null && !vo.getImages().isEmpty()) {
                String converted = java.util.Arrays.stream(vo.getImages().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(ossImageService::convertUrl)
                        .collect(java.util.stream.Collectors.joining(","));
                vo.setImages(converted);
            }
        }
    }
}
