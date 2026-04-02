package com.secondhand.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.secondhand.dto.GoodsDetailResponse;
import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品服务：发布、列表、搜索、详情。
 * <p>继承 {@link IService}，简单 CRUD 可直接用 {@code save}/{@code getById} 等；复杂查询仍走 {@link com.secondhand.mapper.GoodsMapper} 自定义 SQL。</p>
 */
public interface GoodsService extends IService<Goods> {
    Integer publish(Integer userId, Integer categoryId, String title, String description,
                     BigDecimal price, BigDecimal originalPrice);

    List<GoodsImage> saveImages(Integer goodsId, List<String> urls);

    Map<String, Object> listOnSale(int current, int size);

    Map<String, Object> listOnSaleByCategory(Integer categoryId, int current, int size);

    Map<String, Object> searchOnSale(String keyword, int current, int size);

    GoodsDetailResponse detail(Integer goodsId);

    /**
     * 店铺页：按卖家查询在售商品（status=1）。
     * 返回给 service-user/shop 聚合使用，避免跨库查询。
     */
    List<Map<String, Object>> listOnSaleByUser(Integer userId);
}

