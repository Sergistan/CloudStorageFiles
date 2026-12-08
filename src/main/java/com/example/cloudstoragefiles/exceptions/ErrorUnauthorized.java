package com.example.cloudstoragefiles.exceptions;

/**
 * Исключение отсутствия или недействительности авторизации пользователя.
 */
public class ErrorUnauthorized extends RuntimeException {

    /**
     * Создает исключение с сообщением по умолчанию.
     */
    public ErrorUnauthorized() {
        super("Ошибка авторизации");
    }
}
