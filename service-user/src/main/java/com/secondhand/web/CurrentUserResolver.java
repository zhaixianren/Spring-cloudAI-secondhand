package com.secondhand.web;

import com.secondhand.security.jwt.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 从 Session / 网关透传头 / Bearer JWT 解析当前登录用户 ID，供多个 Controller 复用。
 */
@Component
public class CurrentUserResolver {

    private final JwtUtil jwtUtil;

    public CurrentUserResolver(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expire-minutes:43200}") long expireMinutes
    ) {
        this.jwtUtil = new JwtUtil(secret, Duration.ofMinutes(expireMinutes));
    }

    public Integer resolve(HttpSession session, HttpServletRequest request) {
        Object uid = session.getAttribute("USER_ID");
        if (uid instanceof Integer) return (Integer) uid;
        if (uid instanceof Number) return ((Number) uid).intValue();
        if (uid instanceof String s && !s.isBlank()) {
            try {
                return Integer.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
            }
        }

        String fromHeader = request.getHeader("X-User-Id");
        if (fromHeader != null && !fromHeader.isBlank()) {
            try {
                return Integer.valueOf(fromHeader.trim());
            } catch (NumberFormatException ignored) {
            }
        }

        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                Claims claims = jwtUtil.parseAndValidate(auth.substring("Bearer ".length()));
                Object raw = claims.get("userId");
                if (raw instanceof Integer) return (Integer) raw;
                if (raw instanceof Number) return ((Number) raw).intValue();
                if (raw instanceof String s && !s.isBlank()) {
                    return Integer.valueOf(s.trim());
                }
            } catch (JwtException | IllegalArgumentException ignored) {
            }
        }
        return null;
    }
}
