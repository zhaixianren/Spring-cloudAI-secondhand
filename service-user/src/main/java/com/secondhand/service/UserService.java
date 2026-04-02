package com.secondhand.service;

import java.util.Map;

public interface UserService {
    Map<String, Object> getProfile(Integer userId);

    boolean updateProfile(Integer userId, String nickname, String avatarUrl, String address);
}

