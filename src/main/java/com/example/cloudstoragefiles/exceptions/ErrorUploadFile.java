package com.example.cloudstoragefiles.exceptions;

/**
 * Исключение загрузки файла в хранилище.
 */
public class ErrorUploadFile extends RuntimeException {

    /**
     * Создает исключение с сообщением по умолчанию.
     */
    public ErrorUploadFile() {
        super("Ошибка загрузки файла");
    }
}
