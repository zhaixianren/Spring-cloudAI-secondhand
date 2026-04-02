package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.FollowService;
import com.secondhand.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/follow")
@Validated
public class FollowController {
    private final FollowService followService;
    private final CurrentUserResolver currentUserResolver;

    public FollowController(FollowService followService, CurrentUserResolver currentUserResolver) {
        this.followService = followService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/user/{userId}")
    public ApiResponse<Boolean> follow(@PathVariable("userId") Integer userId, HttpSession session, HttpServletRequest request) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        if (uid.equals(userId)) return ApiResponse.error(400, "不能关注自己");
        try {
            return ApiResponse.success(followService.follow(uid, userId));
        } catch (Exception e) {
            return ApiResponse.error(500, "关注失败");
        }
    }

    @DeleteMapping("/user/{userId}")
    public ApiResponse<Boolean> unfollow(@PathVariable("userId") Integer userId, HttpSession session, HttpServletRequest request) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        try {
            return ApiResponse.success(followService.unfollow(uid, userId));
        } catch (Exception e) {
            return ApiResponse.error(500, "取消关注失败");
        }
    }

    @GetMapping("/user/{userId}/check")
    public ApiResponse<Boolean> check(@PathVariable("userId") Integer userId, HttpSession session, HttpServletRequest request) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.success(false);
        return ApiResponse.success(followService.isFollowing(uid, userId));
    }

    @GetMapping("/user/{userId}/followers")
    public ApiResponse<Long> getFollowers(@PathVariable("userId") Integer userId) {
        return ApiResponse.success(followService.getFollowerCount(userId));
    }

    @GetMapping("/user/{userId}/following")
    public ApiResponse<Long> getFollowing(@PathVariable("userId") Integer userId) {
        return ApiResponse.success(followService.getFollowingCount(userId));
    }

    @GetMapping("/my/following")
    public ApiResponse<Map<String, Object>> myFollowing(HttpSession session,
                                                         HttpServletRequest request,
                                                         @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                         @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(followService.listMyFollowing(uid, page, size));
    }

    @GetMapping("/my/followers")
    public ApiResponse<Map<String, Object>> myFollowers(HttpSession session,
                                                         HttpServletRequest request,
                                                         @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                         @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(followService.listMyFollowers(uid, page, size));
    }
}
