package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.AdminService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Validated
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    private boolean checkAdmin(HttpSession session) {
        Object role = session.getAttribute("USER_ROLE");
        return role instanceof Number && ((Number) role).intValue() == 1;
    }

    @GetMapping("/goods/pending")
    public ApiResponse<Map<String, Object>> pending(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                    @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
                                                    HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.listPendingGoods(page, size));
    }

    @PostMapping("/goods/{id}/approve")
    public ApiResponse<Boolean> approve(@PathVariable("id") Integer goodsId, HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.approveGoods(goodsId));
    }

    @PostMapping("/goods/{id}/reject")
    public ApiResponse<Boolean> reject(@PathVariable("id") Integer goodsId,
                                       @RequestParam("reason") String reason,
                                       HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.rejectGoods(goodsId, reason));
    }

    @PostMapping("/goods/{id}/offshelf")
    public ApiResponse<Boolean> offShelf(@PathVariable("id") Integer goodsId,
                                         @RequestParam(value = "reason", required = false) String reason,
                                         HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.offShelfGoods(goodsId, reason));
    }

    @GetMapping("/goods/all")
    public ApiResponse<Map<String, Object>> allGoods(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                     @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
                                                     HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.listAllGoods(page, size));
    }

    @PutMapping("/goods/{id}")
    public ApiResponse<Boolean> updateGoods(@PathVariable("id") Integer goodsId,
                                            @RequestParam("title") String title,
                                            @RequestParam("description") String description,
                                            @RequestParam("price") BigDecimal price,
                                            @RequestParam(value = "originalPrice", required = false) BigDecimal originalPrice,
                                            @RequestParam("categoryId") Integer categoryId,
                                            HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        BigDecimal finalOriginal = originalPrice == null ? BigDecimal.ZERO : originalPrice;
        return ApiResponse.success(adminService.updateGoods(goodsId, title, description, price, finalOriginal, categoryId));
    }

    @DeleteMapping("/goods/images/{imageId}")
    public ApiResponse<Boolean> deleteImage(@PathVariable("imageId") Integer imageId, HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.deleteImage(imageId));
    }

    @GetMapping("/users")
    public ApiResponse<Map<String, Object>> users(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                  @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
                                                  @RequestParam(value = "status", required = false) Byte status,
                                                  HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.listUsers(page, size, status));
    }

    @PostMapping("/users/{id}/disable")
    public ApiResponse<Boolean> disable(@PathVariable("id") Integer userId, HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.disableUser(userId));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(@RequestParam("start") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate start,
                                                  @RequestParam("end") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end,
                                                  HttpSession session) {
        if (!checkAdmin(session)) return ApiResponse.error(403, "需要管理员权限");
        return ApiResponse.success(adminService.stats(start, end));
    }
}
