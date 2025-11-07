package com.secondhand.service.impl;

import com.secondhand.entity.User;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.AuthService;
import com.secondhand.service.VerificationCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final VerificationCodeService verificationCodeService;
    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    public AuthServiceImpl(UserMapper userMapper, VerificationCodeService verificationCodeService) {
        this.userMapper = userMapper;
        this.verificationCodeService = verificationCodeService;
    }
    
    /** 生成随机昵称（xianren_开头 + 6位随机数字）。 */
    private String generateRandomNickname() {
        Random random = new Random();
        int randomNum = random.nextInt(900000) + 100000; // 100000-999999
        return "xianren_" + randomNum;
    }

    @Override
    /** 注册用户（校验手机号唯一、验证码验证），并对密码进行哈希存储。 */
    @Transactional
    public Map<String, Object> register(String phone, String password, String nickname, String verificationCode) {
        // 验证验证码
        if (verificationCode == null || verificationCode.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入验证码");
        }
        if (!verificationCodeService.verify(phone, verificationCode)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }
        
        // 检查手机号是否已注册
        Long count = userMapper.countByPhone(phone);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("手机号已注册");
        }
        
        // 如果未提供昵称，生成随机昵称
        String finalNickname = nickname;
        if (finalNickname == null || finalNickname.trim().isEmpty()) {
            finalNickname = generateRandomNickname();
            log.info("Generated random nickname for phone {}: {}", phone, finalNickname);
        }
        
        // 加密密码
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        
        // 创建用户
        User user = new User();
        user.setPhone(phone);
        user.setPassword(hash);
        user.setNickname(finalNickname);
        // 默认头像路径：/uploads/default_avatar.png
        user.setAvatarUrl("/uploads/default_avatar.png");
        user.setRole((byte)0);
        user.setStatus((byte)1);
        userMapper.insert(user);
        
        log.info("New user registered, id={}, phone={}, nickname={}", user.getUserId(), phone, finalNickname);
        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", finalNickname);
        return resp;
    }

    /** 使用密码登录。 */
    @Override
    public Map<String, Object> login(String phone, String password) {
        System.out.println("AuthServiceImpl.login - 手机号: " + phone);
        User user = userMapper.selectByPhone(phone);
        if (user == null) {
            System.out.println("用户不存在: " + phone);
            throw new IllegalArgumentException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            System.out.println("用户已被禁用: " + phone);
            throw new IllegalArgumentException("账号或密码错误");
        }
        System.out.println("找到用户: userId=" + user.getUserId() + ", role=" + user.getRole());
        System.out.println("验证密码...");
        boolean passwordMatch = BCrypt.checkpw(password, user.getPassword());
        System.out.println("密码验证结果: " + passwordMatch);
        if (!passwordMatch) {
            System.out.println("密码不匹配");
            throw new IllegalArgumentException("账号或密码错误");
        }
        // 更新最后访问时间
        userMapper.updateLastVisitTime(user.getUserId());
        
        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", user.getNickname());
        resp.put("role", user.getRole());
        System.out.println("登录成功，返回数据: " + resp);
        return resp;
    }

    /** 使用验证码登录。 */
    @Override
    public Map<String, Object> loginByCode(String phone, String verificationCode) {
        System.out.println("AuthServiceImpl.loginByCode - 手机号: " + phone);
        
        // 验证验证码
        if (verificationCode == null || verificationCode.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入验证码");
        }
        if (!verificationCodeService.verify(phone, verificationCode)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }
        
        // 查找用户
        User user = userMapper.selectByPhone(phone);
        if (user == null) {
            System.out.println("用户不存在: " + phone);
            throw new IllegalArgumentException("用户不存在，请先注册");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            System.out.println("用户已被禁用: " + phone);
            throw new IllegalArgumentException("账号已被禁用");
        }
        
        System.out.println("验证码登录成功: userId=" + user.getUserId() + ", role=" + user.getRole());
        // 更新最后访问时间
        userMapper.updateLastVisitTime(user.getUserId());
        
        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", user.getNickname());
        resp.put("role", user.getRole());
        System.out.println("登录成功，返回数据: " + resp);
        return resp;
    }

    /** 根据用户ID获取用户信息。 */
    @Override
    public Map<String, Object> getUserInfo(Integer userId) {
        com.secondhand.entity.User user = userMapper.selectById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("userId", user.getUserId());
        resp.put("nickname", user.getNickname());
        resp.put("role", user.getRole());
        resp.put("phone", user.getPhone());
        return resp;
    }
}


