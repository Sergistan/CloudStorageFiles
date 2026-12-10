package com.example.cloudstoragefiles.storage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Модульные тесты дискового хранилища содержимого файлов.
 * Операции выполняются во временной директории теста.
 */
class DiskFileStorageTest {

    /**
     * Ключ файла в хранилище.
     */
    private static final String STORAGE_KEY = "storage-key-1";

    /**
     * Содержимое файла.
     */
    private static final byte[] CONTENT = "file content".getBytes(StandardCharsets.UTF_8);

    private final DiskFileStorage diskFileStorage = new DiskFileStorage();

    @TempDir
    private Path storageDirectory;

    /**
     * Направляет хранилище во временную директорию теста.
     */
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(diskFileStorage, "storagePath", storageDirectory.toString());
    }

    /**
     * Проверяет запись файла на диск под ключом с точным содержимым.
     */
    @Test
    void save() throws IOException {
        diskFileStorage.save(STORAGE_KEY, content());

        Path saved = storageDirectory.resolve(STORAGE_KEY);
        Assertions.assertTrue(Files.exists(saved));
        Assertions.assertArrayEquals(CONTENT, Files.readAllBytes(saved));
    }

    /**
     * Проверяет автоматическое создание каталога хранилища при первом сохранении.
     */
    @Test
    void saveCreatesMissingDirectory() throws IOException {
        ReflectionTestUtils.setField(diskFileStorage, "storagePath",
                storageDirectory.resolve("nested").resolve("storage").toString());

        diskFileStorage.save(STORAGE_KEY, content());

        Assertions.assertTrue(Files.exists(storageDirectory.resolve("nested").resolve("storage").resolve(STORAGE_KEY)));
    }

    /**
     * Проверяет чтение ранее записанного файла по ключу.
     */
    @Test
    void read() throws IOException {
        Files.write(storageDirectory.resolve(STORAGE_KEY), CONTENT);

        Assertions.assertArrayEquals(CONTENT, diskFileStorage.read(STORAGE_KEY));
    }

    /**
     * Проверяет удаление файла с диска по ключу.
     */
    @Test
    void delete() throws IOException {
        Files.write(storageDirectory.resolve(STORAGE_KEY), CONTENT);

        diskFileStorage.delete(STORAGE_KEY);

        Assertions.assertFalse(Files.exists(storageDirectory.resolve(STORAGE_KEY)));
    }

    /**
     * Проверяет отсутствие ошибки при удалении несуществующего файла.
     */
    @Test
    void deleteMissingFile() {
        Assertions.assertDoesNotThrow(() -> diskFileStorage.delete(STORAGE_KEY));
    }

    /**
     * Проверяет исключение при чтении несуществующего файла.
     */
    @Test
    void readMissingFile() {
        Assertions.assertThrows(IOException.class, () -> diskFileStorage.read(STORAGE_KEY));
    }

    /**
     * Создает поток с содержимым файла.
     *
     * @return поток с тестовым содержимым.
     */
    private InputStream content() {
        return new ByteArrayInputStream(CONTENT);
    }
}
