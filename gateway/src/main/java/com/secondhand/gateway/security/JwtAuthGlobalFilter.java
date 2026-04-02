package com.secondhand.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import reactor.core.publisher.Mono;

import java.io.IOException;

/**
 * 网关全局过滤器：
 * - 校验 Authorization: Bearer ...（对 /api/** 强制）
 * - 对无 token/无效 token 直接返回 401
 */
@Component
public class JwtAuthGlobalFilter implements GlobalFilter {

    private final JwtGatewayUtil jwtGatewayUtil;
    private final ObjectMapper objectMapper;

    public JwtAuthGlobalFilter(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expire-minutes:43200}") long expireMinutes,
            ObjectMapper objectMapper
    ) {
        this.jwtGatewayUtil = new JwtGatewayUtil(secret, expireMinutes);
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String method = exchange.getRequest().getMethod() == null ? null : exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getURI().getPath();

        if (isPublicPath(method, path)) {
            return chain.filter(exchange);
        }

        // 仅对 /api/** 强制校验
        if (path == null || !path.startsWith("/api")) {
            return chain.filter(exchange);
        }

        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return unauthorized(exchange, "未登录");
        }

        String token = auth.substring("Bearer ".length());
        try {
            Claims claims = jwtGatewayUtil.parseAndValidate(token);
            // 将校验后的 userId/role 透传给下游，避免每个服务 JWT secret 必须完全一致
            Integer userId = parseUserIdClaim(claims);
            Object roleObj = claims.get("role");
            byte role = roleObj instanceof Number ? ((Number) roleObj).byteValue() : 0;

            if (userId == null) {
                // 理论上不应出现：token 已通过签名校验但 claims 缺失
                return unauthorized(exchange, "token 无效或已过期");
            }

            String userIdStr = String.valueOf(userId);
            String roleStr = String.valueOf(role);
            ServerWebExchange mutated = exchange.mutate()
                    .request(r -> r.header("X-Gateway-Auth", "1")
                            .header("X-User-Id", userIdStr)
                            .header("X-User-Role", roleStr))
                    .build();
            return chain.filter(mutated);
        } catch (JwtException | IllegalArgumentException e) {
            return unauthorized(exchange, "token 无效或已过期");
        }
    }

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

    private boolean isPublicPath(String method, String path) {
        if (path == null) return true;
        boolean isGet = "GET".equalsIgnoreCase(method);
        boolean isGoodsPublicGet = isGet && (
                path.startsWith("/api/goods/list")
                        || path.startsWith("/api/goods/search")
                        || path.matches("^/api/goods/\\d+/?$")
        );
        return path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/swagger-ui.html")
                || path.startsWith("/uploads")
                || path.startsWith("/error")
                || isGoodsPublicGet
                || path.startsWith("/api/health")
                || path.startsWith("/api/test")
                || path.startsWith("/api/auth/login")
                || path.startsWith("/api/auth/login-by-code")
                || path.startsWith("/api/auth/register")
                || path.startsWith("/api/auth/send-code")
                || path.startsWith("/ws");
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        var body = new ApiBody(401, message, null);
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (IOException e) {
            bytes = ("{\"code\":401,\"message\":\"" + message + "\",\"data\":null}").getBytes();
        }
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
    }

    private static class ApiBody {
        public int code;
        public String message;
        public Object data;

        public ApiBody(int code, String message, Object data) {
            this.code = code;
            this.message = message;
            this.data = data;
        }
    }
}

