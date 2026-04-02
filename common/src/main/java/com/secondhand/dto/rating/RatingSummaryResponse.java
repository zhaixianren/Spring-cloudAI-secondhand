package com.secondhand.dto.rating;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RatingSummaryResponse {
    private Integer ratingId;
    private Byte rating;
    private String comment;
    private Boolean isAuto;
    private LocalDateTime createTime;
}
