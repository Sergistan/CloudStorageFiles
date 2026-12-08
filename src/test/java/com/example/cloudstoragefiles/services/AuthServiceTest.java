package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.ErrorBadCredentials;
import com.example.cloudstoragefiles.exceptions.ErrorUnauthorized;
import com.example.cloudstoragefiles.jwt.JWTUtils;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.UserRepository;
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

import static com.example.cloudstoragefiles.TestData.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class AuthServiceTest {
    @InjectMocks
    private AuthService authService;

    @Mock
    private AuthRepository authRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JWTUtils jwtUtils;

    @Test
    void login() {
        Mockito.when(jwtUtils.generateToken(USER_1)).thenReturn(TOKEN_1);
        Mockito.when(userRepository.findUserByLogin(USERNAME_1)).thenReturn(USER_1);
        Assertions.assertEquals(RESPONSE_JWT, authService.login(REQUEST_AUTH));
        Mockito.verify(authenticationManager, Mockito.times(1)).authenticate(USERNAME_PASSWORD_AUTH_TOKEN);
        Mockito.verify(authRepository, Mockito.times(1)).saveAuthenticationUser(TOKEN_1, USER_1);
    }

    @Test
    void loginBadCredentialsException() {
        Mockito.when(authenticationManager.authenticate(USERNAME_PASSWORD_AUTH_TOKEN))
                .thenThrow(new BadCredentialsException("Bad credentials"));
        assertThrows(ErrorBadCredentials.class, () -> authService.login(REQUEST_AUTH));
        Mockito.verify(authRepository, Mockito.times(0)).saveAuthenticationUser(Mockito.anyString(), Mockito.any());
    }

    @Test
    void loginInternalAuthenticationServiceException() {
        Mockito.when(authenticationManager.authenticate(USERNAME_PASSWORD_AUTH_TOKEN))
                .thenThrow(new InternalAuthenticationServiceException("Internal error"));
        assertThrows(ErrorBadCredentials.class, () -> authService.login(REQUEST_AUTH));
        Mockito.verify(authRepository, Mockito.times(0)).saveAuthenticationUser(Mockito.anyString(), Mockito.any());
    }

    @Test
    void loginUnknownUserException() {
        Mockito.when(authenticationManager.authenticate(USERNAME_PASSWORD_AUTH_TOKEN))
                .thenThrow(new BadCredentialsException("Bad credentials"));
        Mockito.when(userRepository.findUserByLogin(USERNAME_1)).thenReturn(null);
        assertThrows(ErrorBadCredentials.class, () -> authService.login(REQUEST_AUTH));
    }

    @Test
    void logout() {
        authService.logout(BEARER_TOKEN);
        Mockito.verify(authRepository, Mockito.times(1)).deleteAuthenticationUserByToken(BEARER_TOKEN_SUBSTRING_7);
    }

    @Test
    void logoutUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> authService.logout(TOKEN_1));
    }
}
