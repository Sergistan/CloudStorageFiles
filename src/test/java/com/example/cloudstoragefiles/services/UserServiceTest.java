package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.repositories.UserRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Модульные тесты сервиса UserService.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    /**
     * Логин первого пользователя.
     */
    private static final String USERNAME_1 = "Username_1";

    /**
     * Логин второго пользователя.
     */
    private static final String USERNAME_2 = "Username_2";

    /**
     * Первый пользователь.
     */
    private static final User USER_1 = new User(1L, USERNAME_1, "Password_1");

    @InjectMocks
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    /**
     * Проверяет успешную загрузку пользователя по логину.
     */
    @Test
    void loadUserByUsername() {
        Mockito.when(userRepository.findUserByLogin(USERNAME_1)).thenReturn(USER_1);
        Assertions.assertEquals(USER_1, userService.loadUserByUsername(USERNAME_1));
    }

    /**
     * Проверяет исключение при загрузке неизвестного пользователя.
     */
    @Test
    void loadUserByUsernameNotFoundException() {
        Mockito.when(userRepository.findUserByLogin(USERNAME_2)).thenReturn(null);
        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername(USERNAME_2));
    }
}
