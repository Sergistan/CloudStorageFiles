package com.example.cloudstoragefiles.models.response;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Элемент списка файлов пользователя с именем и размером.
 */
@Data
@AllArgsConstructor
public class ResponseFile {

    /**
     * Имя файла.
     */
    private String filename;

    /**
     * Размер файла в байтах.
     */
    private long size;
}
