package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "service-auth", url = "http://localhost:8080")
public interface CreditFeignClient {
    @GetMapping("/api/credit/user/{userId}")
    ApiResponse<Map<String, Object>> getUserCredit(@PathVariable("userId") Integer userId);
}

