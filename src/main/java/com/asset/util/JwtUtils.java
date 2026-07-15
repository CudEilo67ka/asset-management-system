package com.asset.util;

import com.asset.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class JwtUtils {
    private static final String USER_ID = "userId";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JwtProperties jwtProperties;
    private final SecretKey key;

    public JwtUtils(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.key = Keys.hmacShaKeyFor(normalizeSecret(jwtProperties.getSecret()).getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username) {
        Date expiration = expirationDate();
        return Jwts.builder()
            .subject(username)
            .claim(USER_ID, userId)
            .issuedAt(new Date())
            .expiration(expiration)
            .signWith(key)
            .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public Long getUserId(String token) {
        Object value = parseToken(token).get(USER_ID);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }

    public String expireTime() {
        return LocalDateTime.ofInstant(expirationDate().toInstant(), ZoneId.systemDefault()).format(FORMATTER);
    }

    private Date expirationDate() {
        LocalDateTime expiration = LocalDateTime.now().plusHours(jwtProperties.getExpireHours());
        return Date.from(expiration.atZone(ZoneId.systemDefault()).toInstant());
    }

    private String normalizeSecret(String secret) {
        String value = StringUtils.hasText(secret) ? secret : "change-this-secret-in-env";
        if (value.length() >= 32) {
            return value;
        }
        return String.format("%-32s", value).replace(' ', '0');
    }
}
