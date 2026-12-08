package com.example.cloudstoragefiles.models.response;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Ответ с описанием ошибки в формате спецификации.
 */
@Data
@AllArgsConstructor
public class ResponseError {

    /**
     * Текст сообщения об ошибке.
     */
    private String message;

    /**
     * Уникальный идентификатор ошибки.
     */
    private int id;
}
