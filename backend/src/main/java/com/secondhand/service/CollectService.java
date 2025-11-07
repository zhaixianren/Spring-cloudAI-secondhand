package com.secondhand.service;

import java.util.Map;

/**
 * 收藏服务：收藏/取消收藏商品，查询收藏列表。
 */
public interface CollectService {
    /** 收藏商品。 */
    boolean collect(Integer userId, Integer goodsId);
    /** 取消收藏。 */
    boolean uncollect(Integer userId, Integer goodsId);
    /** 检查用户是否已收藏该商品。 */
    boolean isCollected(Integer userId, Integer goodsId);
    /** 分页获取用户的收藏列表。 */
    Map<String, Object> listMyCollects(Integer userId, int current, int size);
}





