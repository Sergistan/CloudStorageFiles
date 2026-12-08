package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.FileRepository;
import com.example.cloudstoragefiles.storage.DiskFileStorage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import java.io.IOException;
import java.io.InputStream;

import static com.example.cloudstoragefiles.TestData.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Модульные тесты сервиса FileService.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class FileServiceTest {

    @InjectMocks
    private FileService fileService;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private AuthRepository authRepository;

    @Mock
    private DiskFileStorage diskFileStorage;

    /**
     * Подготавливает общие стабы для всех тестов.
     */
    @BeforeEach
    void setUp() {
        Mockito.when(authRepository.getAuthenticationUserByToken(BEARER_TOKEN_SPLIT)).thenReturn(USER_1);
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_1)).thenReturn(true);
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, NEW_FILENAME)).thenReturn(false);
    }

    /**
     * Проверяет успешную загрузку файла.
     */
    @Test
    void uploadFile() throws IOException {
        fileService.uploadFile(BEARER_TOKEN, FILENAME_2, MULTIPART_FILE);
        Mockito.verify(diskFileStorage, Mockito.times(1)).save(Mockito.anyString(), Mockito.any(InputStream.class));
        Mockito.verify(fileRepository, Mockito.times(1)).save(Mockito.any(File.class));
    }

    /**
     * Проверяет исключение при загрузке файла без авторизации.
     */
    @Test
    void uploadFileUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.uploadFile(TOKEN_1, FILENAME_2, MULTIPART_FILE));
    }

    /**
     * Проверяет исключение при повторной загрузке файла с тем же именем.
     */
    @Test
    void uploadFileDuplicateException() {
        assertThrows(ErrorInputData.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_1, MULTIPART_FILE));
    }

    /**
     * Проверяет исключение при ошибке записи файла на диск.
     */
    @Test
    void uploadFileStorageException() throws IOException {
        Mockito.doThrow(new IOException("Disk error")).when(diskFileStorage).save(Mockito.anyString(), Mockito.any(InputStream.class));
        assertThrows(ErrorUploadFile.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_2, MULTIPART_FILE));
    }

    /**
     * Проверяет исключение при нарушении уникальности имени при параллельной загрузке.
     */
    @Test
    void uploadFileDbDuplicateException() throws IOException {
        Mockito.when(fileRepository.save(Mockito.any(File.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate"));
        assertThrows(ErrorInputData.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_2, MULTIPART_FILE));
        Mockito.verify(diskFileStorage, Mockito.times(1)).delete(Mockito.anyString());
    }

    /**
     * Проверяет очистку файла с диска при ошибке записи метаданных в базу данных.
     */
    @Test
    void uploadFileDbErrorException() throws IOException {
        Mockito.when(fileRepository.save(Mockito.any(File.class)))
                .thenThrow(new DataAccessResourceFailureException("Database unavailable"));
        assertThrows(ErrorUploadFile.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_2, MULTIPART_FILE));
        Mockito.verify(diskFileStorage, Mockito.times(1)).delete(Mockito.anyString());
    }

    /**
     * Проверяет успешное удаление файла.
     */
    @Test
    void deleteFile() throws IOException {
        Mockito.when(fileRepository.deleteByUserAndFilename(USER_1, FILENAME_1)).thenReturn(1);
        fileService.deleteFile(BEARER_TOKEN, FILENAME_1);
        Mockito.verify(diskFileStorage, Mockito.times(1)).delete(STORAGE_KEY_1);
        Mockito.verify(fileRepository, Mockito.times(1)).deleteByUserAndFilename(USER_1, FILENAME_1);
    }

    /**
     * Проверяет исключение при удалении файла без авторизации.
     */
    @Test
    void deleteFileUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.deleteFile(TOKEN_1, FILENAME_1));
    }

    /**
     * Проверяет исключение при удалении файла с пустым именем.
     */
    @Test
    void deleteFileInputDataException() {
        assertThrows(ErrorInputData.class, () -> fileService.deleteFile(BEARER_TOKEN, FILENAME_EMPTY));
    }

    /**
     * Проверяет исключение при удалении несуществующего файла.
     */
    @Test
    void errorDeleteFileException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_2)).thenReturn(null);
        assertThrows(ErrorDeleteFile.class, () -> fileService.deleteFile(BEARER_TOKEN, FILENAME_2));
    }

    /**
     * Проверяет исключение при ошибке удаления файла с диска.
     */
    @Test
    void deleteFileStorageException() throws IOException {
        Mockito.doThrow(new IOException("Disk error")).when(diskFileStorage).delete(STORAGE_KEY_1);
        Mockito.when(fileRepository.deleteByUserAndFilename(USER_1, FILENAME_1)).thenReturn(1);
        assertThrows(ErrorDeleteFile.class, () -> fileService.deleteFile(BEARER_TOKEN, FILENAME_1));
    }

    /**
     * Проверяет успешное скачивание файла.
     */
    @Test
    void downloadFile() throws IOException {
        Mockito.when(diskFileStorage.read(STORAGE_KEY_1)).thenReturn(FILE_CONTENT_1);
        Assertions.assertEquals(FILE_CONTENT_1, fileService.downloadFile(BEARER_TOKEN, FILENAME_1));
    }

    /**
     * Проверяет исключение при скачивании файла без авторизации.
     */
    @Test
    void downloadFileUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.downloadFile(TOKEN_1, FILENAME_1));
    }

    /**
     * Проверяет исключение при скачивании несуществующего файла.
     */
    @Test
    void downloadFileInputDataException() {
        assertThrows(ErrorInputData.class, () -> fileService.downloadFile(BEARER_TOKEN, FILENAME_2));
    }

    /**
     * Проверяет исключение при ошибке чтения файла с диска.
     */
    @Test
    void downloadFileStorageException() throws IOException {
        Mockito.when(diskFileStorage.read(STORAGE_KEY_1)).thenThrow(new IOException("Disk error"));
        assertThrows(ErrorUploadFile.class, () -> fileService.downloadFile(BEARER_TOKEN, FILENAME_1));
    }

    /**
     * Проверяет успешное переименование файла.
     */
    @Test
    void editFileName() throws IOException {
        Mockito.when(fileRepository.setNewFilenameByUserAndFilename(NEW_FILENAME, USER_1, FILENAME_1)).thenReturn(1);
        fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME);
        Mockito.verify(fileRepository, Mockito.times(1)).setNewFilenameByUserAndFilename(NEW_FILENAME, USER_1, FILENAME_1);
        Mockito.verify(diskFileStorage, Mockito.never()).save(Mockito.anyString(), Mockito.any(InputStream.class));
    }

    /**
     * Проверяет исключение при переименовании файла без авторизации.
     */
    @Test
    void editFileNameUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.editFileName(TOKEN_1, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    /**
     * Проверяет исключение при переименовании несуществующего файла.
     */
    @Test
    void editFileNameInputDataException() {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_1)).thenReturn(false);
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    /**
     * Проверяет исключение при переименовании файла в то же имя.
     */
    @Test
    void editFileNameSameNameException() {
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME_REPEAT));
    }

    /**
     * Проверяет исключение при переименовании файла в занятое имя.
     */
    @Test
    void editFileNameNewNameOccupiedException() {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, NEW_FILENAME)).thenReturn(true);
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    /**
     * Проверяет исключение при нарушении уникальности имени при параллельном переименовании.
     */
    @Test
    void editFileNameDbDuplicateException() {
        Mockito.when(fileRepository.setNewFilenameByUserAndFilename(NEW_FILENAME, USER_1, FILENAME_1))
                .thenThrow(new DataIntegrityViolationException("Duplicate"));
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    /**
     * Проверяет успешное получение списка файлов.
     */
    @Test
    void getAllFiles() {
        Mockito.when(fileRepository.findAllByUser(USER_1, PageRequest.of(0, LIMIT))).thenReturn(RESPONSE_FILE_LIST);
        Assertions.assertEquals(RESPONSE_FILE_LIST, fileService.getAllFiles(BEARER_TOKEN, LIMIT));
    }

    /**
     * Проверяет исключение при получении списка файлов без авторизации.
     */
    @Test
    void getAllFilesUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.getAllFiles(TOKEN_1, LIMIT));
    }

    /**
     * Проверяет исключение при получении списка с лимитом null.
     */
    @Test
    void getAllFilesInputDataException() {
        assertThrows(ErrorInputData.class, () -> fileService.getAllFiles(BEARER_TOKEN, LIMIT_NULL));
    }

    /**
     * Проверяет исключение при получении списка с отрицательным лимитом.
     */
    @Test
    void getAllFilesNegativeLimitException() {
        assertThrows(ErrorInputData.class, () -> fileService.getAllFiles(BEARER_TOKEN, LIMIT_NEGATIVE));
    }

    /**
     * Проверяет исключение при ошибке базы данных при получении списка.
     */
    @Test
    void getAllFilesErrorGettingFileListException() {
        Mockito.when(fileRepository.findAllByUser(USER_1, PageRequest.of(0, LIMIT)))
                .thenThrow(new DataAccessResourceFailureException("База данных недоступна"));
        assertThrows(ErrorGettingFileList.class, () -> fileService.getAllFiles(BEARER_TOKEN, LIMIT));
    }
}
