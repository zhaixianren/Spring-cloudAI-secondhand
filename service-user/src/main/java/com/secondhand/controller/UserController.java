package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.config.AppProperties;
import com.secondhand.config.UploadPathResolver;
import com.secondhand.client.OrderFeignClient;
import com.secondhand.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/user")
@Validated
public class UserController {
    private final UserService userService;
    private final AppProperties appProperties;
    private final OrderFeignClient orderFeignClient;

    public UserController(UserService userService, AppProperties appProperties, OrderFeignClient orderFeignClient) {
        this.userService = userService;
        this.appProperties = appProperties;
        this.orderFeignClient = orderFeignClient;
    }

    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> profile(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        return ApiResponse.success(userService.getProfile((Integer) userId));
    }

    /**
     * 公开用户信息：用于商品详情页展示卖家信息（微服务拆分后避免跨库外键/直连 user 表）。
     */
    @GetMapping("/public/{userId}")
    public ApiResponse<Map<String, Object>> publicProfile(@PathVariable("userId") Integer userId) {
        Map<String, Object> profile = userService.getProfile(userId);
        if (profile == null) {
            return ApiResponse.error(404, "用户不存在");
        }
        return ApiResponse.success(profile);
    }

    @PutMapping("/profile")
    public ApiResponse<String> updateProfile(
            @RequestParam("nickname") @NotBlank String nickname,
            @RequestParam(value = "avatarUrl", required = false) String avatarUrl,
            @RequestParam(value = "address", required = false) String address,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        boolean ok = userService.updateProfile((Integer) userId, nickname, avatarUrl, address);
        if (ok) return ApiResponse.success("更新成功");
        return ApiResponse.error(500, "更新失败");
    }


    @PostMapping("/profile")
    public ApiResponse<String> updateProfileLegacy(
            @RequestParam("nickname") @NotBlank String nickname,
            @RequestParam(value = "avatarUrl", required = false) String avatarUrl,
            @RequestParam(value = "address", required = false) String address,
            HttpSession session) {
        return updateProfile(nickname, avatarUrl, address, session);
    }

    @PostMapping("/avatar/upload")
    public ApiResponse<String> uploadAvatar(@RequestParam("file") MultipartFile file, HttpSession session) throws IOException {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        if (file == null || file.isEmpty()) {
            return ApiResponse.error(400, "未选择文件");
        }

        String original = file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(original);
        String lowerExt = ext == null ? "" : ext.toLowerCase();
        if (!lowerExt.equals("jpg") && !lowerExt.equals("jpeg") && !lowerExt.equals("png") && !lowerExt.equals("gif")) {
            return ApiResponse.error(400, "仅支持 JPG/PNG/GIF 格式");
        }

        Path uploadDir = UploadPathResolver.resolveProjectUploadsDirectory(appProperties.getUploadDir());

        String filename = "avatar-" + userId + "-" + UUID.randomUUID() + "." + lowerExt;
        Path dest = uploadDir.resolve(filename);
        file.transferTo(dest.toFile());

        String url = "/uploads/" + filename;
        Map<String, Object> profile = userService.getProfile((Integer) userId);
        String nickname = profile != null && profile.get("nickname") != null ? String.valueOf(profile.get("nickname")) : "用户" + userId;
        String address = profile != null && profile.get("address") != null ? String.valueOf(profile.get("address")) : "";
        userService.updateProfile((Integer) userId, nickname, url, address);

        return ApiResponse.success(url);
    }

    @GetMapping("/trades")
    public ApiResponse<Map<String, Object>> trades(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        List<Map<String, Object>> all = new ArrayList<>();
        try {
            ApiResponse<List<Map<String, Object>>> buyerResp = orderFeignClient.buyerList();
            List<Map<String, Object>> buyer = buyerResp != null ? buyerResp.getData() : null;
            if (buyer != null) {
                for (Map<String, Object> item : buyer) {
                    Map<String, Object> row = new HashMap<>(item);
                    row.put("role", "buyer");
                    Object totalPrice = row.get("totalPrice");
                    if (totalPrice != null && row.get("tradePrice") == null) {
                        row.put("tradePrice", totalPrice);
                    }
                    if (row.get("tradePrice") == null && row.get("goodsPrice") != null) {
                        row.put("tradePrice", row.get("goodsPrice"));
                    }
                    Object st = row.get("orderStatus") != null ? row.get("orderStatus") : row.get("status");
                    row.put("tradeStatus", st != null ? st : 0);
                    all.add(row);
                }
            }
        } catch (Exception ignored) {
        }

        try {
            ApiResponse<List<Map<String, Object>>> sellerResp = orderFeignClient.sellerList();
            List<Map<String, Object>> seller = sellerResp != null ? sellerResp.getData() : null;
            if (seller != null) {
                for (Map<String, Object> item : seller) {
                    Map<String, Object> row = new HashMap<>(item);
                    row.put("role", "seller");
                    Object totalPrice = row.get("totalPrice");
                    if (totalPrice != null && row.get("tradePrice") == null) {
                        row.put("tradePrice", totalPrice);
                    }
                    if (row.get("tradePrice") == null && row.get("goodsPrice") != null) {
                        row.put("tradePrice", row.get("goodsPrice"));
                    }
                    Object st2 = row.get("orderStatus") != null ? row.get("orderStatus") : row.get("status");
                    row.put("tradeStatus", st2 != null ? st2 : 0);
                    all.add(row);
                }
            }
        } catch (Exception ignored) {
        }

        all.sort(Comparator.comparing(m -> String.valueOf(m.getOrDefault("createTime", "")), Comparator.reverseOrder()));

        int p = Math.max(page, 1);
        int s = Math.max(size, 1);
        int start = (p - 1) * s;
        int end = Math.min(start + s, all.size());
        List<Map<String, Object>> records = start < all.size() ? all.subList(start, end) : List.of();

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", all.size());
        result.put("current", p);
        result.put("size", s);
        result.put("pages", (all.size() + s - 1) / s);
        return ApiResponse.success(result);
    }
}

