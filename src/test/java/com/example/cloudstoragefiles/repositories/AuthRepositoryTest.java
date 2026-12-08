package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.User;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.example.cloudstoragefiles.TestData.*;

/**
 * Модульные тесты хранилища активных токенов.
 */
public class AuthRepositoryTest {

    private AuthRepository authRepository;

    /**
     * Создает чистый экземпляр хранилища для каждого теста.
     */
    @BeforeEach
    void setUp() {
        authRepository = new AuthRepository();
    }

    /**
     * Проверяет сохранение токена с пользователем.
     */
    @Test
    void saveAuthenticationUser() {
        authRepository.saveAuthenticationUser(TOKEN_1, USER_1);
        Assertions.assertEquals(USER_1, authRepository.getAuthenticationUserByToken(TOKEN_1));
    }

    /**
     * Проверяет получение null по незарегистрированному токену.
     */
    @Test
    void getAuthenticationUserByUnknownToken() {
        Assertions.assertNull(authRepository.getAuthenticationUserByToken(TOKEN_1));
    }

    /**
     * Проверяет удаление токена из хранилища.
     */
    @Test
    void removeAuthenticationUserByToken() {
        authRepository.saveAuthenticationUser(TOKEN_1, USER_1);
        authRepository.deleteAuthenticationUserByToken(TOKEN_1);
        Assertions.assertNull(authRepository.getAuthenticationUserByToken(TOKEN_1));
    }

    /**
     * Проверяет перезапись пользователя при повторном входе с тем же токеном.
     */
    @Test
    void replaceAuthenticationUserByToken() {
        authRepository.saveAuthenticationUser(TOKEN_1, USER_1);
        authRepository.saveAuthenticationUser(TOKEN_1, USER_2);
        Assertions.assertEquals(USER_2, authRepository.getAuthenticationUserByToken(TOKEN_1));
    }
}
