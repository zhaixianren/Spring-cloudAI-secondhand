package com.secondhand.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Credit score snapshot per user, mapped to `credit_score`.
 */
@Data
@NoArgsConstructor
public class CreditScore {
    private Integer creditId;
    private Integer userId;
    private Byte creditScore;
    private BigDecimal completionRate;
    private BigDecimal disputeRate;
    private LocalDateTime lastUpdateTime;
}
