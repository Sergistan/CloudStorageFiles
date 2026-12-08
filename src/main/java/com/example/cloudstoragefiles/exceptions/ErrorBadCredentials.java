package com.example.cloudstoragefiles.exceptions;

/**
 * Исключение неверных учетных данных при входе.
 */
public class ErrorBadCredentials extends RuntimeException {

    /**
     * Создает исключение с сообщением по умолчанию.
     */
    public ErrorBadCredentials() {
        super("Неверные учетные данные");
    }

    /**
     * Создает исключение с заданным сообщением.
     *
     * @param message описание причины ошибки для журнала.
     */
    public ErrorBadCredentials(String message) {
        super(message);
    }
}
