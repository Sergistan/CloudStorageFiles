package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.User;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Хранилище активных JWT-токенов.
 * Работает в памяти одного экземпляра приложения, поэтому при рестарте токены сбрасываются.
 */
@Repository
public class AuthRepository {

    private final Map<String, User> mapAuthenticationUsers = new ConcurrentHashMap<>();

    /**
     * Сохраняет токен с авторизованным пользователем.
     *
     * @param authToken JWT-токен.
     * @param user авторизованный пользователь.
     */
    public void saveAuthenticationUser(String authToken, User user) {
        mapAuthenticationUsers.put(authToken, user);
    }

    /**
     * Удаляет токен из хранилища при выходе пользователя.
     *
     * @param authToken JWT-токен.
     */
    public void deleteAuthenticationUserByToken(String authToken) {
        mapAuthenticationUsers.remove(authToken);
    }

    /**
     * Возвращает пользователя по токену.
     *
     * @param authToken JWT-токен.
     * @return пользователь или null, если токен не зарегистрирован.
     */
    public User getAuthenticationUserByToken(String authToken) {
        return mapAuthenticationUsers.get(authToken);
    }

}
