package com.secondhand.service;

/**
 * 关注服务：关注/取消关注用户，查询关注状态和粉丝数。
 */
public interface FollowService {
    /** 关注用户。 */
    boolean follow(Integer followerId, Integer followingId);
    /** 取消关注。 */
    boolean unfollow(Integer followerId, Integer followingId);
    /** 检查是否已关注。 */
    boolean isFollowing(Integer followerId, Integer followingId);
    /** 获取粉丝数。 */
    Long getFollowerCount(Integer userId);
    /** 获取关注数。 */
    Long getFollowingCount(Integer userId);
}





