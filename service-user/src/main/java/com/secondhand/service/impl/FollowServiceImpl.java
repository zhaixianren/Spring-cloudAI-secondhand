package com.secondhand.service.impl;

import com.secondhand.entity.Follow;
import com.secondhand.entity.User;
import com.secondhand.mapper.FollowMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.FollowService;
import org.springframework.dao.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FollowServiceImpl implements FollowService {
    private static final Logger log = LoggerFactory.getLogger(FollowServiceImpl.class);
    private final FollowMapper followMapper;
    private final UserMapper userMapper;

    public FollowServiceImpl(FollowMapper followMapper, UserMapper userMapper) {
        this.followMapper = followMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public boolean follow(Integer followerId, Integer followingId) {
        if (followerId.equals(followingId)) {
            return false;
        }
        Follow existing = followMapper.selectByFollowerAndFollowing(followerId, followingId);
        if (existing != null) {
            return true;
        }
        Follow follow = new Follow();
        follow.setFollowerId(followerId);
        follow.setFollowingId(followingId);
        try {
            int result = followMapper.insert(follow);
            if (result > 0) {
                log.info("User {} followed user {}", followerId, followingId);
                return true;
            }
            return false;
        } catch (DataAccessException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            // Idempotent follow: concurrent/double-click can hit unique constraint.
            if (msg.contains("uk_follower_following") || msg.contains("Duplicate entry")) {
                return true;
            }
            log.error("Follow insert failed, followerId={}, followingId={}, msg={}", followerId, followingId, msg, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean unfollow(Integer followerId, Integer followingId) {
        try {
            int result = followMapper.delete(followerId, followingId);
            return result > 0;
        } catch (DataAccessException e) {
            log.error("Follow delete failed, followerId={}, followingId={}", followerId, followingId, e);
            return false;
        }
    }

    @Override
    public boolean isFollowing(Integer followerId, Integer followingId) {
        return followMapper.selectByFollowerAndFollowing(followerId, followingId) != null;
    }

    @Override
    public Long getFollowerCount(Integer userId) {
        return followMapper.countFollowers(userId);
    }

    @Override
    public Long getFollowingCount(Integer userId) {
        return followMapper.countFollowing(userId);
    }

    @Override
    public Map<String, Object> listMyFollowing(Integer userId, int current, int size) {
        int offset = (current - 1) * size;
        List<Follow> follows = followMapper.selectFollowingWithPage(userId, offset, size);
        Long total = followMapper.countFollowing(userId);
        long pages = (total + size - 1) / size;

        List<Map<String, Object>> records = new ArrayList<>();
        for (Follow follow : follows) {
            User target = userMapper.selectById(follow.getFollowingId());
            if (target == null) continue;
            Map<String, Object> item = new HashMap<>();
            item.put("followId", follow.getFollowId());
            item.put("userId", target.getUserId());
            item.put("nickname", target.getNickname());
            item.put("avatarUrl", target.getAvatarUrl());
            item.put("address", target.getAddress());
            item.put("followTime", follow.getCreateTime());
            records.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    public Map<String, Object> listMyFollowers(Integer userId, int current, int size) {
        int offset = (current - 1) * size;
        List<Follow> follows = followMapper.selectFollowersWithPage(userId, offset, size);
        Long total = followMapper.countFollowers(userId);
        long pages = (total + size - 1) / size;

        List<Map<String, Object>> records = new ArrayList<>();
        for (Follow follow : follows) {
            User fan = userMapper.selectById(follow.getFollowerId());
            if (fan == null) continue;
            Map<String, Object> item = new HashMap<>();
            item.put("followId", follow.getFollowId());
            item.put("userId", fan.getUserId());
            item.put("nickname", fan.getNickname());
            item.put("avatarUrl", fan.getAvatarUrl());
            item.put("address", fan.getAddress());
            item.put("followTime", follow.getCreateTime());
            records.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }
}

