package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.User;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.example.cloudstoragefiles.TestData.*;

public class AuthRepositoryTest {

    private AuthRepository authRepository;

    @BeforeEach
    void setUp() {
        authRepository = new AuthRepository();
    }

    @Test
    void saveAuthenticationUser() {
        authRepository.saveAuthenticationUser(TOKEN_1, USER_1);
        Assertions.assertEquals(USER_1, authRepository.getAuthenticationUserByToken(TOKEN_1));
    }

    @Test
    void getAuthenticationUserByUnknownToken() {
        Assertions.assertNull(authRepository.getAuthenticationUserByToken(TOKEN_1));
    }

    @Test
    void removeAuthenticationUserByToken() {
        authRepository.saveAuthenticationUser(TOKEN_1, USER_1);
        authRepository.deleteAuthenticationUserByToken(TOKEN_1);
        Assertions.assertNull(authRepository.getAuthenticationUserByToken(TOKEN_1));
    }

    @Test
    void replaceAuthenticationUserByToken() {
        authRepository.saveAuthenticationUser(TOKEN_1, USER_1);
        authRepository.saveAuthenticationUser(TOKEN_1, USER_2);
        Assertions.assertEquals(USER_2, authRepository.getAuthenticationUserByToken(TOKEN_1));
    }
}
