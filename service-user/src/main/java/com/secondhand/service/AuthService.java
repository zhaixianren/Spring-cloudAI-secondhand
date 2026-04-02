package com.secondhand.service;

import java.util.Map;

public interface AuthService {
    Map<String, Object> register(String phone, String password, String nickname, String verificationCode);

    Map<String, Object> login(String phone, String password);

    Map<String, Object> loginByCode(String phone, String verificationCode);

    Map<String, Object> getUserInfo(Integer userId);
}
