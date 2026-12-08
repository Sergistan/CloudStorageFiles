package com.example.cloudstoragefiles.models.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Запрос на вход с логином и паролем пользователя.
 */
@Data
@AllArgsConstructor
public class RequestAuth {

    /**
     * Логин пользователя.
     */
    @NotBlank
    private String login;

    /**
     * Пароль пользователя.
     */
    @NotBlank
    private String password;
}
