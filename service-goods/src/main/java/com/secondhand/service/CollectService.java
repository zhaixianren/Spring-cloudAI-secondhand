package com.secondhand.service;

/**
 * 仅用于 goods/detail 判断是否已收藏（可选：后续换 Feign）。
 */
public interface CollectService {
    boolean isCollected(Integer userId, Integer goodsId);
}

