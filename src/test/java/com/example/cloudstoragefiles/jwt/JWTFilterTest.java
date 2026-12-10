package com.example.cloudstoragefiles.jwt;

import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.services.UserService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Header;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;

/**
 * Модульные тесты фильтра проверки JWT-токена.
 * Проверяются все развилки: отсутствие токена, неверный префикс, истекший
 * и поврежденный токен, незарегистрированный токен, неизвестный пользователь
 * и не прошедший валидацию токен.
 */
@ExtendWith(MockitoExtension.class)
class JWTFilterTest {

    /**
     * Токен без префикса Bearer.
     */
    private static final String TOKEN_1 = "Token_1";

    /**
     * Токен с префиксом Bearer.
     */
    private static final String BEARER_TOKEN = "Bearer Token";

    /**
     * Часть токена после префикса Bearer.
     */
    private static final String TOKEN_BODY = BEARER_TOKEN.substring(7);

    /**
     * Логин первого пользователя.
     */
    private static final String USERNAME_1 = "Username_1";

    /**
     * Первый пользователь.
     */
    private static final User USER_1 = new User(1L, USERNAME_1, "Password_1");

    @InjectMocks
    private JWTFilter jwtFilter;

    @Mock
    private JWTUtils jwtUtils;

    @Mock
    private UserService userService;

    @Mock
    private AuthRepository authRepository;

    @Mock
    private UserDetails userDetails;

    /**
     * Очищает контекст безопасности перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Очищает контекст безопасности после каждого теста.
     */
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Проверяет пропуск запроса без заголовка auth-token без аутентификации.
     */
    @Test
    void doFilterWithoutTokenHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
    }

    /**
     * Проверяет пропуск запроса с токеном без префикса Bearer без аутентификации.
     */
    @Test
    void doFilterWithTokenWithoutBearerPrefix() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", TOKEN_1);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
        Mockito.verify(jwtUtils, Mockito.never()).getUsernameFromToken(any());
    }

    /**
     * Проверяет установку аутентификации для валидного зарегистрированного токена.
     */
    @Test
    void doFilterWithValidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", BEARER_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();
        Mockito.when(userDetails.getUsername()).thenReturn(USERNAME_1);
        Mockito.when(userDetails.getAuthorities()).thenReturn(List.of());
        Mockito.when(jwtUtils.getUsernameFromToken(TOKEN_BODY)).thenReturn(USERNAME_1);
        Mockito.when(authRepository.getAuthenticationUserByToken(TOKEN_BODY)).thenReturn(USER_1);
        Mockito.when(userService.loadUserByUsername(USERNAME_1)).thenReturn(userDetails);
        Mockito.when(jwtUtils.isValidateToken(TOKEN_BODY, userDetails)).thenReturn(true);

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertEquals(USERNAME_1, SecurityContextHolder.getContext().getAuthentication().getName());
        Assertions.assertNotNull(filterChain.getRequest());
    }

    /**
     * Проверяет удаление истекшего токена из хранилища и пропуск запроса без аутентификации.
     */
    @Test
    void doFilterWithExpiredToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", BEARER_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();
        Mockito.when(jwtUtils.getUsernameFromToken(TOKEN_BODY))
                .thenThrow(new ExpiredJwtException((Header) null, null, "Истек срок действия"));

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
        Mockito.verify(authRepository, Mockito.times(1)).deleteAuthenticationUserByToken(TOKEN_BODY);
    }

    /**
     * Проверяет пропуск запроса с поврежденным токеном без аутентификации.
     */
    @Test
    void doFilterWithMalformedToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", BEARER_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();
        Mockito.when(jwtUtils.getUsernameFromToken(TOKEN_BODY)).thenThrow(new MalformedJwtException("Поврежден"));

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
        Mockito.verify(authRepository, Mockito.never()).deleteAuthenticationUserByToken(any());
    }

    /**
     * Проверяет пропуск запроса с незарегистрированным токеном без аутентификации.
     */
    @Test
    void doFilterWithUnregisteredToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", BEARER_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();
        Mockito.when(jwtUtils.getUsernameFromToken(TOKEN_BODY)).thenReturn(USERNAME_1);
        Mockito.when(authRepository.getAuthenticationUserByToken(TOKEN_BODY)).thenReturn(null);

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
        Mockito.verify(userService, Mockito.never()).loadUserByUsername(any());
    }

    /**
     * Проверяет пропуск запроса, когда пользователь из токена удален из базы данных.
     */
    @Test
    void doFilterWithUnknownUser() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", BEARER_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();
        Mockito.when(jwtUtils.getUsernameFromToken(TOKEN_BODY)).thenReturn(USERNAME_1);
        Mockito.when(authRepository.getAuthenticationUserByToken(TOKEN_BODY)).thenReturn(USER_1);
        Mockito.when(userService.loadUserByUsername(USERNAME_1))
                .thenThrow(new UsernameNotFoundException("Пользователь не найден"));

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
    }

    /**
     * Проверяет пропуск запроса, когда токен не прошел валидацию.
     */
    @Test
    void doFilterWithTokenFailedValidation() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", BEARER_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();
        Mockito.when(jwtUtils.getUsernameFromToken(TOKEN_BODY)).thenReturn(USERNAME_1);
        Mockito.when(authRepository.getAuthenticationUserByToken(TOKEN_BODY)).thenReturn(USER_1);
        Mockito.when(userService.loadUserByUsername(USERNAME_1)).thenReturn(userDetails);
        Mockito.when(jwtUtils.isValidateToken(TOKEN_BODY, userDetails)).thenReturn(false);

        jwtFilter.doFilter(request, response, filterChain);

        Assertions.assertNull(SecurityContextHolder.getContext().getAuthentication());
        Assertions.assertNotNull(filterChain.getRequest());
    }
}
