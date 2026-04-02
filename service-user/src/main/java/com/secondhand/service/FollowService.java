package com.secondhand.service;

import java.util.Map;

/**
 * Follow operations: follow/unfollow user and counters.
 */
public interface FollowService {
    boolean follow(Integer followerId, Integer followingId);

    boolean unfollow(Integer followerId, Integer followingId);

    boolean isFollowing(Integer followerId, Integer followingId);

    Long getFollowerCount(Integer userId);

    Long getFollowingCount(Integer userId);

    Map<String, Object> listMyFollowing(Integer userId, int current, int size);

    Map<String, Object> listMyFollowers(Integer userId, int current, int size);
}

