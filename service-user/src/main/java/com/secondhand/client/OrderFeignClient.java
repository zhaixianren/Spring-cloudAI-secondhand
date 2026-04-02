package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@FeignClient(name = "service-order", url = "${service.order.base-url:http://localhost:8086}")
public interface OrderFeignClient {

    @GetMapping("/api/order/buyer/list")
    ApiResponse<List<Map<String, Object>>> buyerList();

    @GetMapping("/api/order/seller/list")
    ApiResponse<List<Map<String, Object>>> sellerList();
}

