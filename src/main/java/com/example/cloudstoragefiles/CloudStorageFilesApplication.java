package com.example.cloudstoragefiles;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Точка входа Spring Boot приложения облачного хранилища файлов.
 */
@SpringBootApplication
public class CloudStorageFilesApplication {

    /**
     * Запускает приложение и встроенный веб-сервер.
     *
     * @param args аргументы командной строки.
     */
    public static void main(String[] args) {
        SpringApplication.run(CloudStorageFilesApplication.class, args);
    }

}
