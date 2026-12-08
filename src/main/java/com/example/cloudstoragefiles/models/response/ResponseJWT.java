package com.example.cloudstoragefiles.models.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Ответ на успешный вход с JWT-токеном пользователя.
 *
 * @param authToken JWT-токен для авторизации запросов.
 */
public record ResponseJWT(@JsonProperty("auth-token") String authToken) {

}
