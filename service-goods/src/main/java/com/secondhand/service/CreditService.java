package com.secondhand.service;

import java.util.Map;

/**
 * 信用服务（先做接口占位，便于 goods/detail 在缺少信用服务时可降级）。
 */
public interface CreditService {
    Map<String, Object> getUserCredit(Integer userId);

    String getCreditLevelByRating(Integer userId);
}

