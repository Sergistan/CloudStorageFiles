package com.example.cloudstoragefiles.exceptions;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Генератор уникальных идентификаторов ошибок для ответов клиенту.
 */
@Component
public class ErrorIdGenerator {

    private final AtomicInteger counter = new AtomicInteger();

    /**
     * Возвращает следующий уникальный идентификатор ошибки.
     *
     * @return порядковый номер ошибки.
     */
    public int nextId() {
        return counter.incrementAndGet();
    }
}
