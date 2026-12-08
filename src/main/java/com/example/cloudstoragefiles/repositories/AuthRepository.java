package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.User;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// хранилище активных JWT-токенов: токен -> авторизованный пользователь.
// работает в памяти одного экземпляра приложения: при рестарте токены сбрасываются
@Repository
public class AuthRepository {

    private final Map<String, User> mapAuthenticationUsers = new ConcurrentHashMap<>();

    public void saveAuthenticationUser(String authToken, User user) {
        mapAuthenticationUsers.put(authToken, user);
    }

    public void deleteAuthenticationUserByToken(String authToken) {
        mapAuthenticationUsers.remove(authToken);
    }

    public User getAuthenticationUserByToken(String authToken) {
        return mapAuthenticationUsers.get(authToken);
    }

}
