package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.RecommendationService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 推荐控制器：基于图片内容的相似检索。
 */
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {
	private final RecommendationService recommendationService;
	public RecommendController(RecommendationService recommendationService) { this.recommendationService = recommendationService; }

    /** 根据上传图片内容推荐相似商品（Top-5）。 */
    @PostMapping("/image")
	public ApiResponse<List<Integer>> byImage(@RequestParam("file") MultipartFile file) throws Exception {
		String name = file.getOriginalFilename();
		if (name == null) name = "";
		String lower = name.toLowerCase();
		if (!(lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png"))) {
			return ApiResponse.error(400, "仅支持 JPG/PNG 格式");
		}
		List<Integer> ids = recommendationService.recommendByImage(file.getBytes());
		return ApiResponse.success(ids);
	}
}
