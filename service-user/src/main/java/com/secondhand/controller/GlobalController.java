package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GlobalController {

    @GetMapping({"/health", "/health/"})
    public ApiResponse<String> health() {
        return ApiResponse.success("服务运行正常");
    }
}
