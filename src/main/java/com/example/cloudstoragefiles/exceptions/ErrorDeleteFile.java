package com.example.cloudstoragefiles.exceptions;

/**
 * Исключение удаления файла из хранилища.
 */
public class ErrorDeleteFile extends RuntimeException {

    /**
     * Создает исключение с сообщением по умолчанию.
     */
    public ErrorDeleteFile() {
        super("Ошибка удаления файла");
    }

    /**
     * Создает исключение с заданным сообщением.
     *
     * @param message описание причины ошибки для журнала.
     */
    public ErrorDeleteFile(String message) {
        super(message);
    }
}
