package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.ErrorBadCredentials;
import com.example.cloudstoragefiles.exceptions.ErrorUnauthorized;
import com.example.cloudstoragefiles.jwt.JWTUtils;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static com.example.cloudstoragefiles.TestData.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Модульные тесты сервиса AuthService.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class AuthServiceTest {

    @InjectMocks
    private AuthService authService;

    @Mock
    private AuthRepository authRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JWTUtils jwtUtils;

    /**
     * Проверяет успешный вход с выдачей токена.
     */
    @Test
    void login() {
        UsernamePasswordAuthenticationToken authenticated =
                new UsernamePasswordAuthenticationToken(USER_1, null, USER_1.getAuthorities());
        Mockito.when(authenticationManager.authenticate(USERNAME_PASSWORD_AUTH_TOKEN)).thenReturn(authenticated);
        Mockito.when(jwtUtils.generateToken(USER_1)).thenReturn(TOKEN_1);

        Assertions.assertEquals(RESPONSE_JWT, authService.login(REQUEST_AUTH));

        Mockito.verify(authRepository, Mockito.times(1)).saveAuthenticationUser(TOKEN_1, USER_1);
    }

    /**
     * Проверяет исключение при входе с неверным паролем.
     */
    @Test
    void loginBadCredentialsException() {
        Mockito.when(authenticationManager.authenticate(USERNAME_PASSWORD_AUTH_TOKEN))
                .thenThrow(new BadCredentialsException("Bad credentials"));
        assertThrows(ErrorBadCredentials.class, () -> authService.login(REQUEST_AUTH));
        Mockito.verify(authRepository, Mockito.times(0)).saveAuthenticationUser(Mockito.anyString(), Mockito.any());
    }

    /**
     * Проверяет исключение при входе с неизвестным логином.
     */
    @Test
    void loginInternalAuthenticationServiceException() {
        Mockito.when(authenticationManager.authenticate(USERNAME_PASSWORD_AUTH_TOKEN))
                .thenThrow(new InternalAuthenticationServiceException("Internal error"));
        assertThrows(ErrorBadCredentials.class, () -> authService.login(REQUEST_AUTH));
        Mockito.verify(authRepository, Mockito.times(0)).saveAuthenticationUser(Mockito.anyString(), Mockito.any());
    }

    /**
     * Проверяет успешный выход с удалением токена.
     */
    @Test
    void logout() {
        authService.logout(BEARER_TOKEN);
        Mockito.verify(authRepository, Mockito.times(1)).deleteAuthenticationUserByToken(BEARER_TOKEN_SUBSTRING_7);
    }

    /**
     * Проверяет исключение при выходе с некорректным заголовком токена.
     */
    @Test
    void logoutUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> authService.logout(TOKEN_1));
    }
}
