package com.example.cloudstoragefiles.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Хранилище содержимого файлов на диске.
 * Каждый файл сохраняется под уникальным ключом storageKey, поэтому
 * имена файлов разных пользователей не конфликтуют, а переименование
 * не затрагивает файлы на диске.
 */
@Component
public class DiskFileStorage {

    @Value("${storage.path}")
    private String storagePath;

    /**
     * Сохраняет содержимое файла на диск под заданным ключом.
     *
     * @param storageKey уникальный ключ файла на диске.
     * @param content поток с содержимым файла.
     * @throws IOException при ошибке записи на диск.
     */
    public void save(String storageKey, InputStream content) throws IOException {
        Files.createDirectories(rootDirectory());
        Files.copy(content, resolve(storageKey), StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Читает содержимое файла с диска.
     *
     * @param storageKey уникальный ключ файла на диске.
     * @return массив байтов с содержимым файла.
     * @throws IOException при ошибке чтения файла.
     */
    public byte[] read(String storageKey) throws IOException {
        return Files.readAllBytes(resolve(storageKey));
    }

    /**
     * Удаляет файл с диска, если он существует.
     *
     * @param storageKey уникальный ключ файла на диске.
     * @throws IOException при ошибке удаления файла.
     */
    public void delete(String storageKey) throws IOException {
        Files.deleteIfExists(resolve(storageKey));
    }

    /**
     * Возвращает корневой каталог хранилища.
     *
     * @return путь к каталогу хранилища.
     */
    private Path rootDirectory() {
        return Path.of(storagePath);
    }

    /**
     * Строит путь к файлу по ключу.
     *
     * @param storageKey уникальный ключ файла на диске.
     * @return путь к файлу в хранилище.
     */
    private Path resolve(String storageKey) {
        return rootDirectory().resolve(storageKey);
    }
}
