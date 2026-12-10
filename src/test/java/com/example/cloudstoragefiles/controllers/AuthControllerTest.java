package com.example.cloudstoragefiles.controllers;

import com.example.cloudstoragefiles.exceptions.ErrorBadCredentials;
import com.example.cloudstoragefiles.exceptions.ErrorIdGenerator;
import com.example.cloudstoragefiles.exceptions.ErrorUnauthorized;
import com.example.cloudstoragefiles.jwt.JWTFilter;
import com.example.cloudstoragefiles.models.response.ResponseJWT;
import com.example.cloudstoragefiles.services.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Тесты слоя контроллера входа и выхода без фильтров безопасности.
 * Сервис подменяется заглушкой, обработка ошибок проверяется через реальный ExceptionControllerAdvice.
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ErrorIdGenerator.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private JWTFilter jwtFilter;

    /**
     * Проверяет успешный вход с выдачей токена.
     */
    @Test
    void login() throws Exception {
        when(authService.login(any())).thenReturn(new ResponseJWT("jwt-token"));
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"user@ya.ru\",\"password\":\"111\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auth-token").value("jwt-token"));
    }

    /**
     * Проверяет ответ 400 и текст ошибки при неверных учетных данных.
     */
    @Test
    void loginBadCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new ErrorBadCredentials("Неверный логин или пароль"));
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"user@ya.ru\",\"password\":\"wrong\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error Bad Credentials"))
                .andExpect(jsonPath("$.id").exists());
    }

    /**
     * Проверяет ответ 400 при пустом логине и пароле в теле запроса.
     */
    @Test
    void loginValidationFailed() throws Exception {
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error Input Data"));
    }

    /**
     * Проверяет успешный выход из системы.
     */
    @Test
    void logout() throws Exception {
        mockMvc.perform(post("/logout")
                        .header("auth-token", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(content().string("Success logout"));
    }

    /**
     * Проверяет ответ 401 при выходе с некорректным заголовком токена.
     */
    @Test
    void logoutUnauthorized() throws Exception {
        doThrow(new ErrorUnauthorized("Неверный формат заголовка auth-token")).when(authService).logout(any());
        mockMvc.perform(post("/logout")
                        .header("auth-token", "token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Error Unauthorized"));
    }
}
