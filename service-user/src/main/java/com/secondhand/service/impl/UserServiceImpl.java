package com.secondhand.service.impl;

import com.secondhand.entity.User;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {
    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserMapper userMapper;

    public UserServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public Map<String, Object> getProfile(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return null;
        Map<String, Object> map = new HashMap<>();
        map.put("userId", user.getUserId());
        map.put("phone", user.getPhone());
        map.put("nickname", user.getNickname());
        map.put("avatarUrl", user.getAvatarUrl());
        map.put("address", user.getAddress());
        map.put("role", user.getRole());
        map.put("status", user.getStatus());
        return map;
    }

    @Override
    @Transactional
    public boolean updateProfile(Integer userId, String nickname, String avatarUrl, String address) {
        int result = userMapper.updateProfile(userId, nickname, avatarUrl, address);
        if (result > 0) {
            log.info("Updated profile for user {}", userId);
            return true;
        }
        return false;
    }
}

