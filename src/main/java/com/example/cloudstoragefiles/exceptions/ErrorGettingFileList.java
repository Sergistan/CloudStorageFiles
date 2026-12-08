package com.example.cloudstoragefiles.exceptions;

/**
 * Исключение получения списка файлов пользователя.
 */
public class ErrorGettingFileList extends RuntimeException {

    /**
     * Создает исключение с сообщением по умолчанию.
     */
    public ErrorGettingFileList() {
        super("Ошибка получения списка файлов");
    }
}
