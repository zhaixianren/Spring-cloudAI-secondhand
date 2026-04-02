package com.secondhand.client;

import com.secondhand.common.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "service-notification", url = "http://localhost:8083")
public interface NotificationFeignClient {

    @PostMapping("/api/notification/create")
    ApiResponse<String> createNotification(
            @RequestParam("userId") Integer userId,
            @RequestParam("type") String type,
            @RequestParam("title") String title,
            @RequestParam("content") String content,
            @RequestParam(value = "relatedId", required = false) Integer relatedId,
            @RequestParam(value = "relatedType", required = false) String relatedType,
            @RequestParam(value = "actionUrl", required = false) String actionUrl
    );
}

