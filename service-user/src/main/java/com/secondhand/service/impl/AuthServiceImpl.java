package com.secondhand.service.impl;

import com.secondhand.entity.User;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.AuthService;
import com.secondhand.service.VerificationCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private final UserMapper userMapper;
    private final VerificationCodeService verificationCodeService;

    public AuthServiceImpl(UserMapper userMapper, VerificationCodeService verificationCodeService) {
        this.userMapper = userMapper;
        this.verificationCodeService = verificationCodeService;
    }

    private String generateRandomNickname() {
        Random random = new Random();
        int randomNum = random.nextInt(900000) + 100000;
        return "xianren_" + randomNum;
    }

    @Override
    @Transactional
    public Map<String, Object> register(String phone, String password, String nickname, String verificationCode) {
        if (verificationCode == null || verificationCode.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入验证码");
        }
        if (!verificationCodeService.verify(phone, verificationCode)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        Long count = userMapper.countByPhone(phone);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("手机号已注册");
        }

        String finalNickname = nickname;
        if (finalNickname == null || finalNickname.trim().isEmpty()) {
            finalNickname = generateRandomNickname();
        }

        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        User user = new User();
        user.setPhone(phone);
        user.setPassword(hash);
        user.setNickname(finalNickname);
        user.setAvatarUrl("/uploads/default_avatar.png");
        user.setRole((byte) 0);
        user.setStatus((byte) 1);
        userMapper.insert(user);

        log.info("New user registered, id={}, phone={}", user.getUserId(), phone);
        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", finalNickname);
        return resp;
    }

    @Override
    public Map<String, Object> login(String phone, String password) {
        User user = userMapper.selectByPhone(phone);
        if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        if (!BCrypt.checkpw(password, user.getPassword())) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        userMapper.updateLastVisitTime(user.getUserId());

        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", user.getNickname());
        resp.put("role", user.getRole());
        resp.put("avatarUrl", user.getAvatarUrl());
        return resp;
    }

    @Override
    public Map<String, Object> loginByCode(String phone, String verificationCode) {
        if (verificationCode == null || verificationCode.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入验证码");
        }
        if (!verificationCodeService.verify(phone, verificationCode)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        User user = userMapper.selectByPhone(phone);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在，请先注册");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new IllegalArgumentException("账号已被禁用");
        }
        userMapper.updateLastVisitTime(user.getUserId());

        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", user.getNickname());
        resp.put("role", user.getRole());
        resp.put("avatarUrl", user.getAvatarUrl());
        return resp;
    }

    @Override
    public Map<String, Object> getUserInfo(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", user.getNickname());
        resp.put("role", user.getRole());
        resp.put("phone", user.getPhone());
        resp.put("avatarUrl", user.getAvatarUrl());
        return resp;
    }
}
