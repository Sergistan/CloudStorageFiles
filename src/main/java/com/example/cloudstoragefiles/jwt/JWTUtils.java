package com.example.cloudstoragefiles.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.function.Function;

/**
 * Утилита генерации и проверки JWT-токенов.
 * Токены подписываются алгоритмом HS512 секретным ключом из конфигурации.
 */
@Component
public class JWTUtils {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration-minutes:30}")
    private long expirationMinutes;

    /**
     * Генерирует JWT-токен для пользователя.
     *
     * @param userDetails данные авторизованного пользователя.
     * @return подписанный JWT-токен.
     */
    public String generateToken(UserDetails userDetails) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expirationMinutes * 60_000L))
                .signWith(getSigningKey(), Jwts.SIG.HS512)
                .compact();
    }

    /**
     * Проверяет соответствие токена пользователю и срок действия токена.
     * Истекший токен считается невалидным, а не ошибкой разбора.
     *
     * @param token JWT-токен.
     * @param userDetails данные пользователя для сверки.
     * @return true, если токен валиден.
     */
    public boolean isValidateToken(String token, UserDetails userDetails) {
        try {
            final String username = getUsernameFromToken(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (ExpiredJwtException e) {
            return false;
        }
    }

    /**
     * Проверяет, истек ли срок действия токена.
     *
     * @param token JWT-токен.
     * @return true, если срок действия истек.
     */
    private boolean isTokenExpired(String token) {
        final Date expiration = getClaimFromToken(token, Claims::getExpiration);
        return expiration.before(new Date());
    }

    /**
     * Извлекает имя пользователя из токена.
     *
     * @param token JWT-токен.
     * @return имя пользователя.
     */
    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }

    /**
     * Извлекает заданную часть полезной нагрузки токена.
     *
     * @param token JWT-токен.
     * @param claimsResolver функция выборки нужного поля из Claims.
     * @param <T> тип возвращаемого значения.
     * @return выбранная часть полезной нагрузки.
     */
    public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claimsResolver.apply(claims);
    }

    /**
     * Строит секретный ключ подписи из base64-строки в конфигурации.
     *
     * @return секретный ключ для алгоритма HS512.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }
}
