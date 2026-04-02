package com.secondhand.service;

import java.util.List;

/**
 * 推荐服务：基于图片检索相似商品。
 */
public interface RecommendationService {
    /**
     * 根据上传图片（字节流）返回 Top 相似商品 ID 列表。
     */
    List<Integer> recommendByImage(byte[] imageBytes);
}

