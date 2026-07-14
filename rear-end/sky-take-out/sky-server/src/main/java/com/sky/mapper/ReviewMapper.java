package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.Review;
import com.sky.vo.review.ReviewVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评价 Mapper 接口
 * <p>
 * 提供订单评价数据访问，支持联表查询评价详情及分页列表。
 * </p>
 */
@Mapper
public interface ReviewMapper extends BaseMapper<Review> {
    List<ReviewVO> selectReviewList(@Param("dishId") Long dishId,
                                    @Param("orderId") Long orderId,
                                    @Param("rating") Integer rating,
                                    @Param("hasReply") Boolean hasReply);

    List<ReviewVO> selectReviewListByPage(Page<ReviewVO> page,
                                          @Param("dishId") Long dishId,
                                          @Param("orderId") Long orderId,
                                          @Param("rating") Integer rating,
                                          @Param("hasReply") Boolean hasReply);

    ReviewVO selectReviewById(@Param("id") Long id);
}
