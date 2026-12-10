package com.example.cloudstoragefiles.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

/**
 * Модульные тесты утилиты генерации и проверки JWT-токенов.
 */
@ExtendWith(MockitoExtension.class)
class JWTUtilsTest {

    /**
     * Имя пользователя для токена.
     */
    private static final String USERNAME = "user@ya.ru";

    /**
     * Секретный ключ из 64 нулевых байтов в base64, достаточный для HS512.
     */
    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[64]);

    /**
     * Срок жизни токена в минутах.
     */
    private static final long EXPIRATION_MINUTES = 30;

    private final JWTUtils jwtUtils = new JWTUtils();
    private final UserDetails userDetails = Mockito.mock(UserDetails.class);

    /**
     * Подготавливает ключ, срок жизни токена и заглушку пользователя.
     */
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(jwtUtils, "expirationMinutes", EXPIRATION_MINUTES);
        Mockito.when(userDetails.getUsername()).thenReturn(USERNAME);
    }

    /**
     * Проверяет извлечение имени пользователя из сгенерированного токена.
     */
    @Test
    void generateToken() {
        String token = jwtUtils.generateToken(userDetails);
        Assertions.assertEquals(USERNAME, jwtUtils.getUsernameFromToken(token));
    }

    /**
     * Проверяет успешную валидацию токена владельца.
     */
    @Test
    void isValidateToken() {
        String token = jwtUtils.generateToken(userDetails);
        Assertions.assertTrue(jwtUtils.isValidateToken(token, userDetails));
    }

    /**
     * Проверяет провал валидации при несовпадении имени пользователя.
     */
    @Test
    void isValidateTokenWrongUsername() {
        String token = jwtUtils.generateToken(userDetails);
        UserDetails other = Mockito.mock(UserDetails.class);
        Mockito.when(other.getUsername()).thenReturn("other@ya.ru");
        Assertions.assertFalse(jwtUtils.isValidateToken(token, other));
    }

    /**
     * Проверяет провал валидации истекшего токена и исключение при его разборе.
     */
    @Test
    void isValidateTokenExpired() {
        ReflectionTestUtils.setField(jwtUtils, "expirationMinutes", -1L);
        String token = jwtUtils.generateToken(userDetails);
        Assertions.assertFalse(jwtUtils.isValidateToken(token, userDetails));
        Assertions.assertThrows(ExpiredJwtException.class, () -> jwtUtils.getUsernameFromToken(token));
    }
}
