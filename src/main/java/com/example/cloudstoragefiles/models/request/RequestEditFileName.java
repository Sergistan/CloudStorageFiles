package com.example.cloudstoragefiles.models.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Запрос на переименование файла с новым именем.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestEditFileName {

    /**
     * Новое имя файла.
     */
    private String filename;
}
