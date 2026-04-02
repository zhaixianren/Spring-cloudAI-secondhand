package com.secondhand.service;

import com.secondhand.dto.rating.RatingDetailResponse;

/**
 * 预留：后续可改为 {@code @FeignClient} 调用 service-rating；与 rating 服务返回结构一致。
 */
public interface RatingService {
    RatingDetailResponse getRatingByOrderId(Integer orderId);
}
