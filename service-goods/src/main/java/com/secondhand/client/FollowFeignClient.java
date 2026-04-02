package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "service-user", contextId = "followCountFeign", url = "http://localhost:8087")
public interface FollowFeignClient {
    @GetMapping("/api/follow/user/{userId}/followers")
    ApiResponse<Long> getFollowerCount(@PathVariable("userId") Integer userId);
}

