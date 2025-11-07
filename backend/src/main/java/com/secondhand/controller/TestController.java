package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 测试控制器，用于验证前后端连接
 */
@RestController
@RequestMapping("/api/test")
public class TestController {
    
    @GetMapping("/ping")
    public ApiResponse<Map<String, Object>> ping() {
        System.out.println("收到测试请求");
        Map<String, Object> data = new HashMap<>();
        data.put("message", "后端服务正常运行");
        data.put("timestamp", System.currentTimeMillis());
        return ApiResponse.success(data);
    }
}

