package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.security.jwt.JwtUtil;
import com.secondhand.service.AuthService;
import com.secondhand.service.VerificationCodeService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    private final AuthService authService;
    private final VerificationCodeService verificationCodeService;
    private final JwtUtil jwtUtil;

    public AuthController(
            AuthService authService,
            VerificationCodeService verificationCodeService,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expire-minutes:43200}") long expireMinutes
    ) {
        this.authService = authService;
        this.verificationCodeService = verificationCodeService;
        this.jwtUtil = new JwtUtil(secret, Duration.ofMinutes(expireMinutes));
    }

    @PostMapping("/send-code")
    public ApiResponse<String> sendCode(@RequestParam("phone") @NotBlank String phone) {
        try {
            String code = verificationCodeService.generateAndSend(phone);
            return ApiResponse.success("验证码已发送，请查看控制台", code);
        } catch (Exception ex) {
            return ApiResponse.error(500, "发送验证码失败: " + ex.getMessage());
        }
    }

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestParam("phone") @NotBlank String phone,
                                                     @RequestParam("password") @NotBlank String password,
                                                     @RequestParam("passwordConfirm") @NotBlank String passwordConfirm,
                                                     @RequestParam("verificationCode") @NotBlank String verificationCode,
                                                     @RequestParam(value = "nickname", required = false) String nickname) {
        try {
            if (!password.equals(passwordConfirm)) {
                return ApiResponse.error(4001, "两次输入的密码不一致");
            }
            Map<String, Object> resp = authService.register(phone, password, nickname, verificationCode);
            return ApiResponse.success("注册成功", resp);
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(4001, ex.getMessage());
        }
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestParam("phone") @NotBlank String phone,
                                                  @RequestParam("password") @NotBlank String password,
                                                  HttpSession session) {
        try {
            Map<String, Object> resp = authService.login(phone, password);
            Integer userId = (Integer) resp.get("userId");
            Byte role = (Byte) resp.get("role");
            String token = jwtUtil.createToken(userId, role);
            resp.put("accessToken", token);
            return ApiResponse.success("登录成功", resp);
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(4002, ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error(500, "登录异常: " + ex.getMessage());
        }
    }

    @PostMapping("/login-by-code")
    public ApiResponse<Map<String, Object>> loginByCode(@RequestParam("phone") @NotBlank String phone,
                                                        @RequestParam("verificationCode") @NotBlank String verificationCode,
                                                        HttpSession session) {
        try {
            Map<String, Object> resp = authService.loginByCode(phone, verificationCode);
            Integer userId = (Integer) resp.get("userId");
            Byte role = (Byte) resp.get("role");
            String token = jwtUtil.createToken(userId, role);
            resp.put("accessToken", token);
            return ApiResponse.success("登录成功", resp);
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(4002, ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error(500, "登录异常: " + ex.getMessage());
        }
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpSession session) {
        session.invalidate();
        return ApiResponse.success(null);
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        try {
            Map<String, Object> userInfo = authService.getUserInfo((Integer) userId);
            return ApiResponse.success(userInfo);
        } catch (Exception e) {
            Map<String, Object> resp = new HashMap<>();
            resp.put("userId", userId);
            resp.put("role", session.getAttribute("USER_ROLE"));
            return ApiResponse.success(resp);
        }
    }
}
