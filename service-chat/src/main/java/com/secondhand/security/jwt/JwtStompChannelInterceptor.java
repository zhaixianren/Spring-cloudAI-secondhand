package com.secondhand.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

/**
 * WebSocket STOMP 鉴权拦截器：
 * - 在 STOMP CONNECT 阶段从 native headers 中读取 Authorization: Bearer ...
 * - 校验 JWT 并把 userId 写入 Principal，供后续 @MessageMapping 使用。
 */
public class JwtStompChannelInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;

    public JwtStompChannelInterceptor(String secret, long expireMinutes) {
        this.jwtUtil = new JwtUtil(secret, java.time.Duration.ofMinutes(expireMinutes));
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        // 只在 CONNECT 阶段做鉴权
        if (accessor.getCommand() == StompCommand.CONNECT) {
            String authHeader = firstNonBlankNativeHeader(accessor, "Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return null;
            }

            String token = authHeader.substring("Bearer ".length());
            try {
                Claims claims = jwtUtil.parseAndValidate(token);
                Integer userId = claims.get("userId", Integer.class);
                if (userId == null) return null;

                Authentication authentication = new UsernamePasswordAuthenticationToken(
                        userId.toString(),
                        null,
                        java.util.Collections.emptyList()
                );
                accessor.setUser(authentication);
            } catch (JwtException | IllegalArgumentException e) {
                return null;
            }
        }

        return message;
    }

    private static String firstNonBlankNativeHeader(StompHeaderAccessor accessor, String headerName) {
        String v = accessor.getFirstNativeHeader(headerName);
        if (v != null) {
            v = v.trim();
            if (!v.isEmpty()) return v;
        }
        return null;
    }
}

