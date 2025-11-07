package com.secondhand.service.impl;

import com.secondhand.entity.Follow;
import com.secondhand.mapper.FollowMapper;
import com.secondhand.service.FollowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FollowServiceImpl implements FollowService {
    private static final Logger log = LoggerFactory.getLogger(FollowServiceImpl.class);
    private final FollowMapper followMapper;

    public FollowServiceImpl(FollowMapper followMapper) {
        this.followMapper = followMapper;
    }

    @Override
    @Transactional
    public boolean follow(Integer followerId, Integer followingId) {
        // 不能关注自己
        if (followerId.equals(followingId)) {
            return false;
        }
        
        // 检查是否已关注
        Follow existing = followMapper.selectByFollowerAndFollowing(followerId, followingId);
        if (existing != null) {
            log.info("User {} already follows user {}", followerId, followingId);
            return true;
        }
        
        // 添加关注
        Follow follow = new Follow();
        follow.setFollowerId(followerId);
        follow.setFollowingId(followingId);
        int result = followMapper.insert(follow);
        
        if (result > 0) {
            log.info("User {} followed user {}", followerId, followingId);
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public boolean unfollow(Integer followerId, Integer followingId) {
        int result = followMapper.delete(followerId, followingId);
        if (result > 0) {
            log.info("User {} unfollowed user {}", followerId, followingId);
            return true;
        }
        return false;
    }

    @Override
    public boolean isFollowing(Integer followerId, Integer followingId) {
        Follow follow = followMapper.selectByFollowerAndFollowing(followerId, followingId);
        return follow != null;
    }

    @Override
    public Long getFollowerCount(Integer userId) {
        return followMapper.countFollowers(userId);
    }

    @Override
    public Long getFollowingCount(Integer userId) {
        return followMapper.countFollowing(userId);
    }
}





