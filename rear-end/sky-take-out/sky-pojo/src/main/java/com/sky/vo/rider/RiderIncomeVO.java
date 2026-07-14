package com.sky.vo.rider;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 骑手收入响应 VO
 * <p>
 * 骑手收入概览，包含今日/本周/本月/累计收入及可用余额，
 * 附带收入明细记录列表。
 * </p>
 */
@Data
public class RiderIncomeVO {
    private BigDecimal todayIncome;
    private BigDecimal weekIncome;
    private BigDecimal monthIncome;
    private BigDecimal totalIncome;
    private BigDecimal availableBalance;
    private List<IncomeRecord> records;

    @Data
    public static class IncomeRecord {
        private Long id;
        private Long orderId;
        private String orderNumber;
        private BigDecimal amount;
        private Integer type;
        private String typeText;
        private LocalDateTime createTime;
    }
}
