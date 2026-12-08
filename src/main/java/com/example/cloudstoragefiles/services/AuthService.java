package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.ErrorBadCredentials;
import com.example.cloudstoragefiles.exceptions.ErrorUnauthorized;
import com.example.cloudstoragefiles.jwt.JWTUtils;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestAuth;
import com.example.cloudstoragefiles.models.response.ResponseJWT;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Сервис аутентификации пользователей.
 * Отвечает за вход, выдачу JWT-токена и выход из системы.
 */
@Service
public class AuthService {

    private final AuthRepository authRepository;
    private final JWTUtils jwtUtils;
    private final AuthenticationManager authenticationManager;

    public AuthService(AuthRepository authRepository, JWTUtils jwtUtils, AuthenticationManager authenticationManager) {
        this.authRepository = authRepository;
        this.jwtUtils = jwtUtils;
        this.authenticationManager = authenticationManager;
    }

    /**
     * Авторизует пользователя и выдает JWT-токен.
     * При неверном логине или пароле возвращает ошибку 400.
     *
     * @param requestAuth запрос с логином и паролем.
     * @return ответ с JWT-токеном.
     */
    public ResponseJWT login(RequestAuth requestAuth) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(requestAuth.getLogin(), requestAuth.getPassword()));
        } catch (BadCredentialsException | InternalAuthenticationServiceException e) {
            throw new ErrorBadCredentials("Неудачный вход пользователя " + requestAuth.getLogin());
        }
        User user = (User) authentication.getPrincipal();

        String token = jwtUtils.generateToken(user);
        authRepository.saveAuthenticationUser(token, user);
        return new ResponseJWT(token);
    }

    /**
     * Выполняет выход пользователя и удаляет его токен из хранилища.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     */
    public void logout(String authToken) {
        if (StringUtils.isBlank(authToken) || !authToken.startsWith("Bearer ")) {
            throw new ErrorUnauthorized("Неверный формат заголовка auth-token при выходе");
        }
        authRepository.deleteAuthenticationUserByToken(authToken.substring(7));
    }
}
