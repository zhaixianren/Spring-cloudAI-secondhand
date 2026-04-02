package com.secondhand.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * 网关端 JWT 校验工具类（只负责验证，不负责签发）。
 */
public class JwtGatewayUtil {
    private final SecretKey secretKey;
    private final Duration expire;

    public JwtGatewayUtil(String secret, long expireMinutes) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expire = Duration.ofMinutes(expireMinutes);
    }

    public Claims parseAndValidate(String token) throws JwtException {
        return Jwts.parser()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}

