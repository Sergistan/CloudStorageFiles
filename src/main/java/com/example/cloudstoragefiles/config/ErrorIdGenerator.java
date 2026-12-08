package com.example.cloudstoragefiles.config;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

@Component
public class ErrorIdGenerator {

    private final AtomicInteger counter = new AtomicInteger();

    public int nextId() {
        return counter.incrementAndGet();
    }
}
