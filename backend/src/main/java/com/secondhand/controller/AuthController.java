package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.AuthService;
import com.secondhand.service.VerificationCodeService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.HashMap;

/**
 * 认证控制器：注册、登录、登出与会话信息。
 */
@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    private final AuthService authService;
    private final VerificationCodeService verificationCodeService;

    public AuthController(AuthService authService, VerificationCodeService verificationCodeService) {
        this.authService = authService;
        this.verificationCodeService = verificationCodeService;
    }
    
    /** 发送验证码（模拟）。 */
    @PostMapping("/send-code")
    public ApiResponse<String> sendCode(@RequestParam("phone") @NotBlank String phone) {
        try {
            String code = verificationCodeService.generateAndSend(phone);
            return ApiResponse.success("验证码已发送，请查看控制台", code);
        } catch (Exception ex) {
            return ApiResponse.error(500, "发送验证码失败: " + ex.getMessage());
        }
    }

    /** 通过手机号与密码注册新用户（需要验证码）。 */
    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestParam("phone") @NotBlank String phone,
                                                     @RequestParam("password") @NotBlank String password,
                                                     @RequestParam("passwordConfirm") @NotBlank String passwordConfirm,
                                                     @RequestParam("verificationCode") @NotBlank String verificationCode,
                                                     @RequestParam(value = "nickname", required = false) String nickname) {
        try {
            // 验证密码确认
            if (!password.equals(passwordConfirm)) {
                return ApiResponse.error(4001, "两次输入的密码不一致");
            }
            
            Map<String, Object> resp = authService.register(phone, password, nickname, verificationCode);
            return ApiResponse.success("注册成功", resp);
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(4001, ex.getMessage());
        }
    }

    /** 使用手机号与密码登录，并写入会话属性。 */
    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestParam("phone") @NotBlank String phone,
                                                  @RequestParam("password") @NotBlank String password,
                                                  HttpSession session) {
        System.out.println("========================================");
        System.out.println("收到密码登录请求: phone=" + phone);
        System.out.println("请求时间: " + new java.util.Date());
        try {
            Map<String, Object> resp = authService.login(phone, password);
            session.setAttribute("USER_ID", resp.get("userId"));
            session.setAttribute("USER_ROLE", resp.get("role"));
            System.out.println("登录成功: userId=" + resp.get("userId") + ", role=" + resp.get("role"));
            System.out.println("========================================");
            return ApiResponse.success("登录成功", resp);
        } catch (IllegalArgumentException ex) {
            System.out.println("登录失败: " + ex.getMessage());
            System.out.println("========================================");
            return ApiResponse.error(4002, ex.getMessage());
        } catch (Exception ex) {
            System.out.println("登录异常: " + ex.getClass().getName() + " - " + ex.getMessage());
            ex.printStackTrace();
            System.out.println("========================================");
            return ApiResponse.error(500, "登录异常: " + ex.getMessage());
        }
    }
    
    /** 使用手机号与验证码登录，并写入会话属性。 */
    @PostMapping("/login-by-code")
    public ApiResponse<Map<String, Object>> loginByCode(@RequestParam("phone") @NotBlank String phone,
                                                        @RequestParam("verificationCode") @NotBlank String verificationCode,
                                                        HttpSession session) {
        System.out.println("========================================");
        System.out.println("收到验证码登录请求: phone=" + phone);
        System.out.println("请求时间: " + new java.util.Date());
        try {
            Map<String, Object> resp = authService.loginByCode(phone, verificationCode);
            session.setAttribute("USER_ID", resp.get("userId"));
            session.setAttribute("USER_ROLE", resp.get("role"));
            System.out.println("验证码登录成功: userId=" + resp.get("userId") + ", role=" + resp.get("role"));
            System.out.println("========================================");
            return ApiResponse.success("登录成功", resp);
        } catch (IllegalArgumentException ex) {
            System.out.println("登录失败: " + ex.getMessage());
            System.out.println("========================================");
            return ApiResponse.error(4002, ex.getMessage());
        } catch (Exception ex) {
            System.out.println("登录异常: " + ex.getClass().getName() + " - " + ex.getMessage());
            ex.printStackTrace();
            System.out.println("========================================");
            return ApiResponse.error(500, "登录异常: " + ex.getMessage());
        }
    }

    /** 使当前会话失效（登出）。 */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpSession session) {
        session.invalidate();
        return ApiResponse.success(null);
    }

    /** 获取当前会话的用户简要信息。 */
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        // 从数据库获取用户详细信息（包括nickname）
        try {
            Map<String, Object> userInfo = authService.getUserInfo((Integer) userId);
            return ApiResponse.success(userInfo);
        } catch (Exception e) {
            // 如果获取失败，返回基本信息
            Map<String, Object> resp = new HashMap<>();
            resp.put("userId", userId);
            resp.put("role", session.getAttribute("USER_ROLE"));
            return ApiResponse.success(resp);
        }
    }
}


