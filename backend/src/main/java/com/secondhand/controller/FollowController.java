package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.FollowService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

/**
 * 关注控制器：关注/取消关注用户，查询关注状态和粉丝数。
 */
@RestController
@RequestMapping("/api/follow")
public class FollowController {
    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    /** 关注用户。 */
    @PostMapping("/user/{userId}")
    public ApiResponse<Boolean> follow(@PathVariable("userId") Integer userId, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.error(401, "未登录");
        boolean ok = followService.follow((Integer) uid, userId);
        return ApiResponse.success(ok);
    }

    /** 取消关注。 */
    @DeleteMapping("/user/{userId}")
    public ApiResponse<Boolean> unfollow(@PathVariable("userId") Integer userId, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.error(401, "未登录");
        boolean ok = followService.unfollow((Integer) uid, userId);
        return ApiResponse.success(ok);
    }

    /** 检查是否已关注。 */
    @GetMapping("/user/{userId}/check")
    public ApiResponse<Boolean> check(@PathVariable("userId") Integer userId, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.success(false);
        boolean following = followService.isFollowing((Integer) uid, userId);
        return ApiResponse.success(following);
    }

    /** 获取粉丝数。 */
    @GetMapping("/user/{userId}/followers")
    public ApiResponse<Long> getFollowers(@PathVariable("userId") Integer userId) {
        Long count = followService.getFollowerCount(userId);
        return ApiResponse.success(count);
    }

    /** 获取关注数。 */
    @GetMapping("/user/{userId}/following")
    public ApiResponse<Long> getFollowing(@PathVariable("userId") Integer userId) {
        Long count = followService.getFollowingCount(userId);
        return ApiResponse.success(count);
    }
}





