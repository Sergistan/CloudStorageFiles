package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.User;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Интеграционные тесты репозитория пользователей на базе Testcontainers.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class UserRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private UserRepository userRepository;

    /**
     * Создает тестового пользователя перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        User user = new User(null, "test_login", "test_password");
        userRepository.save(user);
    }

    /**
     * Проверяет поиск пользователя по логину.
     */
    @Test
    void findUserByLogin() {
        Assertions.assertEquals("test_login", userRepository.findUserByLogin("test_login").getLogin());
    }

    /**
     * Проверяет возврат null при поиске несуществующего пользователя.
     */
    @Test
    void notFindUserByLogin() {
        Assertions.assertNull(userRepository.findUserByLogin("missing_login"));
    }
}
