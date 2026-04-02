package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "service-user", url = "${service.user.base-url:http://localhost:8087}")
public interface UserFeignClient {

    @GetMapping("/api/user/public/{userId}")
    ApiResponse<Map<String, Object>> publicProfile(@PathVariable("userId") Integer userId);
}

