package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Интеграционные тесты репозитория файлов на базе Testcontainers.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class FileRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private FileRepository fileRepository;

    @Autowired
    private UserRepository userRepository;

    private User savedUser;
    private File savedFile;

    /**
     * Создает тестового пользователя с файлом перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        User user = new User(null, "test_login", "test_password");
        savedUser = userRepository.save(user);

        File file = new File("Random_filename", LocalDateTime.now(), 100L, "storage_key_1", savedUser);
        savedFile = fileRepository.save(file);
    }

    /**
     * Проверяет удаление файла пользователя по имени.
     */
    @Test
    void deleteByUserAndFilename() {
        File beforeDelete = fileRepository.findByUserAndFilename(savedUser, savedFile.getFilename());
        Assertions.assertNotNull(beforeDelete);
        int deletedRows = fileRepository.deleteByUserAndFilename(savedUser, savedFile.getFilename());
        Assertions.assertEquals(1, deletedRows);
    }

    /**
     * Проверяет поиск файла пользователя по имени.
     */
    @Test
    void findByUserAndFilename() {
        Assertions.assertEquals(savedFile, fileRepository.findByUserAndFilename(savedUser, savedFile.getFilename()));
    }

    /**
     * Проверяет возврат null при поиске несуществующего файла.
     */
    @Test
    void findByUserAndFilenameNotFound() {
        Assertions.assertNull(fileRepository.findByUserAndFilename(savedUser, "missing_file"));
    }

    /**
     * Проверяет признак существования файла пользователя по имени.
     */
    @Test
    void existsByUserAndFilename() {
        Assertions.assertTrue(fileRepository.existsByUserAndFilename(savedUser, savedFile.getFilename()));
    }

    /**
     * Проверяет признак существования несуществующего файла.
     */
    @Test
    void existsByUserAndFilenameNotFound() {
        Assertions.assertFalse(fileRepository.existsByUserAndFilename(savedUser, "missing_file"));
    }

    /**
     * Проверяет запрет сохранения двух файлов с одинаковым ключом хранилища.
     */
    @Test
    void saveDuplicateStorageKey() {
        File duplicate = new File("Duplicate_key_filename", LocalDateTime.now(), 100L, savedFile.getStorageKey(), savedUser);
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> fileRepository.saveAndFlush(duplicate));
    }

    /**
     * Проверяет, что разные пользователи могут иметь файлы с одинаковым именем.
     */
    @Test
    void saveSameFilenameForDifferentUsers() {
        User otherUser = userRepository.save(new User(null, "other_login", "other_password"));
        File sameNameFile = new File(savedFile.getFilename(), LocalDateTime.now(), 200L, "other_storage_key", otherUser);
        Assertions.assertNotNull(fileRepository.saveAndFlush(sameNameFile));
    }

    /**
     * Проверяет переименование файла пользователя.
     */
    @Test
    void setNewFilenameByUserAndFilename() {
        File file = new File("Rename_filename", LocalDateTime.now(), 100L, "storage_key_2", savedUser);
        File saved = fileRepository.save(file);

        int updatedRowCount = fileRepository.setNewFilenameByUserAndFilename("New_name", savedUser, saved.getFilename());
        Assertions.assertEquals(1, updatedRowCount);

        Assertions.assertEquals("New_name", fileRepository.findByUserAndFilename(savedUser, "New_name").getFilename());
    }

    /**
     * Проверяет получение всех файлов пользователя с именами и размерами.
     */
    @Test
    void findAllByUser() {
        File second = new File("Second_filename", LocalDateTime.now(), 200L, "storage_key_3", savedUser);
        fileRepository.save(second);

        List<ResponseFile> files = fileRepository.findAllByUser(savedUser, PageRequest.of(0, 10));
        Assertions.assertEquals(2, files.size());
        Assertions.assertTrue(files.contains(new ResponseFile(savedFile.getFilename(), savedFile.getSize())));
        Assertions.assertTrue(files.contains(new ResponseFile(second.getFilename(), second.getSize())));
    }

    /**
     * Проверяет применение лимита при получении списка файлов.
     */
    @Test
    void findAllByUserWithLimit() {
        File second = new File("Second_filename", LocalDateTime.now(), 200L, "storage_key_3", savedUser);
        fileRepository.save(second);

        List<ResponseFile> files = fileRepository.findAllByUser(savedUser, PageRequest.of(0, 1));
        Assertions.assertEquals(1, files.size());
    }
}
