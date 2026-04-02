package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@FeignClient(contextId = "goodsAdminFeign", name = "service-goods", url = "${service.goods.base-url:http://localhost:8082}")
public interface GoodsAdminFeignClient {

    @PostMapping("/internal/admin/goods/{id}/approve")
    ApiResponse<Boolean> approve(@PathVariable("id") Integer goodsId);

    @PostMapping("/internal/admin/goods/{id}/reject")
    ApiResponse<Boolean> reject(@PathVariable("id") Integer goodsId,
                                @RequestParam(value = "reason", required = false) String reason);

    @PostMapping("/internal/admin/goods/{id}/offshelf")
    ApiResponse<Boolean> offShelf(@PathVariable("id") Integer goodsId,
                                  @RequestParam(value = "reason", required = false) String reason);

    @GetMapping("/internal/admin/goods/pending")
    ApiResponse<Map<String, Object>> pending(@RequestParam(value = "page", defaultValue = "1") int page,
                                               @RequestParam(value = "size", defaultValue = "10") int size);

    @GetMapping("/internal/admin/goods/all")
    ApiResponse<Map<String, Object>> all(@RequestParam(value = "page", defaultValue = "1") int page,
                                         @RequestParam(value = "size", defaultValue = "10") int size);
}

