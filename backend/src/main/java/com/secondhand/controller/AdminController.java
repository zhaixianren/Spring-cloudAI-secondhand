package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.AdminService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/**
 * 管理控制器：商品审核流程、用户管理、数据统计。
 * 需要管理员权限（role=1）才能访问。
 */
@RestController
@RequestMapping("/api/admin")
@Validated
public class AdminController {
	private final AdminService adminService;
	public AdminController(AdminService adminService) { this.adminService = adminService; }
	
	/**
	 * 检查当前用户是否为管理员
	 */
	private boolean checkAdmin(HttpSession session) {
		Object role = session.getAttribute("USER_ROLE");
		if (role == null) {
			return false;
		}
		// 处理不同类型的role值（可能是Byte、Integer等）
		if (role instanceof Number) {
			return ((Number) role).intValue() == 1;
		}
		return false;
	}

    /** 分页获取待审核商品。 */
    @GetMapping("/goods/pending")
	public ApiResponse<Map<String, Object>> pending(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
	                                         @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
	                                         HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.listPendingGoods(page, size));
	}

    /** 审核通过商品，置为在售（status=1）。 */
    @PostMapping("/goods/{id}/approve")
	public ApiResponse<Boolean> approve(@PathVariable("id") Integer goodsId, HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.approveGoods(goodsId));
	}

    /** 驳回商品（status=4），需填写理由。 */
    @PostMapping("/goods/{id}/reject")
	public ApiResponse<Boolean> reject(@PathVariable("id") Integer goodsId,
	                                   @RequestParam("reason") String reason,
	                                   HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.rejectGoods(goodsId, reason));
	}

    /** 下架违规商品（status=3）。 */
    @PostMapping("/goods/{id}/offshelf")
	public ApiResponse<Boolean> offShelf(@PathVariable("id") Integer goodsId,
	                                     @RequestParam(value = "reason", required = false) String reason,
	                                     HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.offShelfGoods(goodsId, reason));
	}

    /** 分页获取所有商品（管理员查看所有商品）。 */
    @GetMapping("/goods/all")
	public ApiResponse<Map<String, Object>> allGoods(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
	                                         @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
	                                         HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.listAllGoods(page, size));
	}

    /** 更新商品信息（管理员修改）。 */
    @PutMapping("/goods/{id}")
	public ApiResponse<Boolean> updateGoods(@PathVariable("id") Integer goodsId,
	                                       @RequestParam("title") String title,
	                                       @RequestParam("description") String description,
	                                       @RequestParam("price") java.math.BigDecimal price,
	                                       @RequestParam(value = "originalPrice", required = false) java.math.BigDecimal originalPrice,
	                                       @RequestParam("categoryId") Integer categoryId,
	                                       HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.updateGoods(goodsId, title, description, price, 
		                                                    originalPrice != null ? originalPrice : java.math.BigDecimal.ZERO, categoryId));
	}

    /** 删除商品图片（管理员操作）。 */
    @DeleteMapping("/goods/images/{imageId}")
	public ApiResponse<Boolean> deleteImage(@PathVariable("imageId") Integer imageId, HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.deleteImage(imageId));
	}

    /** 分页获取用户列表（可按状态筛选）。 */
    @GetMapping("/users")
	public ApiResponse<Map<String, Object>> users(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
	                                      @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
	                                      @RequestParam(value = "status", required = false) Byte status,
	                                      HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.listUsers(page, size, status));
	}

    /** 禁用用户账号（status=0）。 */
    @PostMapping("/users/{id}/disable")
	public ApiResponse<Boolean> disable(@PathVariable("id") Integer userId, HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.disableUser(userId));
	}

    /** 获取统计数据（指定起止日期）。 */
    @GetMapping("/stats")
	public ApiResponse<Map<String, Object>> stats(@RequestParam("start") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate start,
	                                              @RequestParam("end") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end,
	                                              HttpSession session) {
		if (!checkAdmin(session)) {
			return ApiResponse.error(403, "需要管理员权限");
		}
		return ApiResponse.success(adminService.stats(start, end));
	}
}
