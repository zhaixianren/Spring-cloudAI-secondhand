package com.secondhand.service;

import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品服务：发布、列表、搜索、详情。
 */
public interface GoodsService {
    /** 创建待审核的商品记录。 */
    Integer publish(Integer userId, Integer categoryId, String title, String description, BigDecimal price, BigDecimal originalPrice);
    /** 持久化商品图片 URL 列表。 */
    List<GoodsImage> saveImages(Integer goodsId, List<String> urls);
    /** 分页获取在售商品。 */
    Map<String, Object> listOnSale(int current, int size);
    /** 按分类分页获取在售商品。 */
    Map<String, Object> listOnSaleByCategory(Integer categoryId, int current, int size);
    /** 关键字搜索在售商品。 */
    Map<String, Object> searchOnSale(String keyword, int current, int size);
    /** 获取包含图片的商品详情。 */
    Map<String, Object> detail(Integer goodsId);
}


