package com.secondhand.service;

import java.util.Map;

/**
 * 认证服务：用户注册与登录。
 */
public interface AuthService {
    /** 使用手机号注册用户（需要验证码）。 */
    Map<String, Object> register(String phone, String password, String nickname, String verificationCode);
    /** 使用密码登录。 */
    Map<String, Object> login(String phone, String password);
    /** 使用验证码登录。 */
    Map<String, Object> loginByCode(String phone, String verificationCode);
    /** 根据用户ID获取用户信息。 */
    Map<String, Object> getUserInfo(Integer userId);
}


