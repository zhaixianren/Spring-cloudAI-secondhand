package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "service-user", contextId = "collectCheckFeign", url = "http://localhost:8087")
public interface CollectFeignClient {
    @GetMapping("/api/collect/goods/{goodsId}/check")
    ApiResponse<Boolean> check(@PathVariable("goodsId") Integer goodsId);
}

