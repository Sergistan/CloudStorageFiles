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

    /**
     * Создает исключение с заданным сообщением.
     *
     * @param message описание причины ошибки для журнала.
     */
    public ErrorUploadFile(String message) {
        super(message);
    }
}
