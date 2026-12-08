package com.example.cloudstoragefiles.controllers;

import com.example.cloudstoragefiles.models.request.RequestAuth;
import com.example.cloudstoragefiles.models.response.ResponseJWT;
import com.example.cloudstoragefiles.services.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Контроллер операций входа и выхода пользователя.
 */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Авторизует пользователя по логину и паролю.
     *
     * @param requestAuth запрос с логином и паролем.
     * @return JWT-токен для последующих запросов.
     */
    @PostMapping("/login")
    public ResponseEntity<ResponseJWT> login(@Valid @RequestBody RequestAuth requestAuth) {
        ResponseJWT token = authService.login(requestAuth);
        return ResponseEntity.ok(token);
    }

    /**
     * Завершает сессию пользователя и удаляет его токен из хранилища.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @return сообщение об успешном выходе.
     */
    @PostMapping("/logout")
    public ResponseEntity<String> logout(@RequestHeader("auth-token") String authToken) {
        authService.logout(authToken);
        return ResponseEntity.ok("Success logout");
    }

}
