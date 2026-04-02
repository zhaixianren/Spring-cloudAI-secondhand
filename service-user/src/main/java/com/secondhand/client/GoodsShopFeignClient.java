package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

@FeignClient(contextId = "goodsShopFeign", name = "service-goods", url = "${service.goods.base-url:http://localhost:8085}")
public interface GoodsShopFeignClient {

    @GetMapping("/api/goods/user/{userId}/on-sale")
    ApiResponse<List<Map<String, Object>>> onSaleByUser(@PathVariable("userId") Integer userId);
}

