package com.secondhand.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.secondhand.common.ApiResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;

/**
 * JWT 鉴权过滤器：
 * - 解析 `Authorization: Bearer ...`
 * - 校验签名与过期时间
 * - 将 userId/role 写入 HttpSession（兼容现有控制器的 session.getAttribute 逻辑）
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expire-minutes:43200}") long expireMinutes,
            ObjectMapper objectMapper
    ) {
        this.jwtUtil = new JwtUtil(secret, Duration.ofMinutes(expireMinutes));
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String method = request.getMethod();
        String uri = request.getRequestURI();

        if (Objects.equals(method, "OPTIONS") || uri == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // 放行：swagger、上传、错误页等
        if (isPublicPath(method, uri)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 仅对 /api 下的非公共接口强制校验
        if (!uri.startsWith("/api")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 兼容：优先使用网关透传的身份头（网关已完成 JWT 校验）
        String gatewayAuth = request.getHeader("X-Gateway-Auth");
        String gatewayUserId = request.getHeader("X-User-Id");
        String gatewayRole = request.getHeader("X-User-Role");
        boolean trustGatewayHeaders = "1".equals(gatewayAuth) && gatewayUserId != null && !gatewayUserId.isBlank();
        if (trustGatewayHeaders) {
            try {
                Integer userId = Integer.valueOf(gatewayUserId.trim());
                byte role = 0;
                if (gatewayRole != null && !gatewayRole.isBlank()) {
                    Object parsed;
                    try {
                        // 角色在 token 中通常是 byte/number
                        parsed = Byte.valueOf(gatewayRole.trim());
                    } catch (Exception ex) {
                        parsed = ((Number) Integer.valueOf(gatewayRole.trim())).byteValue();
                    }
                    if (parsed instanceof Byte) {
                        role = (Byte) parsed;
                    }
                }

                var session = request.getSession(true);
                session.setAttribute("USER_ID", userId);
                session.setAttribute("USER_ROLE", role);
                filterChain.doFilter(request, response);
                return;
            } catch (Exception ignored) {
                // 头不可信/解析失败则继续走原来的 Bearer 验证逻辑
            }
        }

        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            unauthorized(response, "未登录");
            return;
        }

        String token = auth.substring("Bearer ".length());
        try {
            Claims claims = jwtUtil.parseAndValidate(token);
            Integer userId = parseUserIdClaim(claims);
            Object roleObj = claims.get("role");
            byte role = roleObj instanceof Number ? ((Number) roleObj).byteValue() : 0;

            if (userId == null) {
                unauthorized(response, "token 无效或已过期");
                return;
            }

            // 兼容：让现有控制器仍可用 session.getAttribute("USER_ID")
            var session = request.getSession(true);
            session.setAttribute("USER_ID", userId);
            session.setAttribute("USER_ROLE", role);

            filterChain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException e) {
            unauthorized(response, "token 无效或已过期");
        }
    }

    private boolean isPublicPath(String method, String uri) {
        boolean isGet = "GET".equalsIgnoreCase(method);
        boolean isPost = "POST".equalsIgnoreCase(method);
        boolean isGoodsPublicGet = isGet && (
                uri.startsWith("/api/goods/list")
                        || uri.startsWith("/api/goods/search")
                        || uri.matches("^/api/goods/\\d+/?$")
        );
        boolean isInternalNotificationCreate = isPost && uri.startsWith("/api/notification/create");
        return uri.startsWith("/v3/api-docs")
                || uri.startsWith("/swagger-ui")
                || uri.startsWith("/swagger-ui.html")
                || uri.startsWith("/uploads")
                || uri.startsWith("/error")
                || isGoodsPublicGet
                || isInternalNotificationCreate
                || uri.startsWith("/api/user/public/")
                || uri.startsWith("/api/health")
                || uri.startsWith("/api/test")
                // auth 登录/注册相关放行
                || uri.startsWith("/api/auth/login")
                || uri.startsWith("/api/auth/login-by-code")
                || uri.startsWith("/api/auth/register")
                || uri.startsWith("/api/auth/send-code")
                || uri.startsWith("/ws");
    }

    /** JWT 里 userId 可能是 Integer 或 Long（JSON 数字解析差异），避免 get(..., Integer.class) 为 null。 */
    private static Integer parseUserIdClaim(Claims claims) {
        Integer userId = claims.get("userId", Integer.class);
        if (userId != null) {
            return userId;
        }
        Object raw = claims.get("userId");
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        if (raw instanceof String s && !s.isBlank()) {
            try {
                return Integer.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(401, message));
    }
}

