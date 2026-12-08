package com.example.cloudstoragefiles.exceptions;

/**
 * Исключение недопустимых входных данных запроса.
 */
public class ErrorInputData extends RuntimeException {

    /**
     * Создает исключение с сообщением по умолчанию.
     */
    public ErrorInputData() {
        super("Ошибка входных данных");
    }
}
