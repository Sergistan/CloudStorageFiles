package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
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
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Модульные тесты сервиса FileService.
 */
@ExtendWith(MockitoExtension.class)
public class FileServiceTest {

    /**
     * Токен без префикса Bearer.
     */
    private static final String TOKEN_1 = "Token_1";

    /**
     * Токен с префиксом Bearer.
     */
    private static final String BEARER_TOKEN = "Bearer Token";

    /**
     * Часть токена после префикса Bearer.
     */
    private static final String TOKEN_BODY = BEARER_TOKEN.substring(7);

    /**
     * Первый пользователь.
     */
    private static final User USER_1 = new User(1L, "Username_1", "Password_1");

    /**
     * Имя первого файла.
     */
    private static final String FILENAME_1 = "Filename_1";

    /**
     * Имя второго файла.
     */
    private static final String FILENAME_2 = "Filename_2";

    /**
     * Пустое имя файла.
     */
    private static final String FILENAME_EMPTY = null;

    /**
     * Новое имя файла при переименовании.
     */
    private static final String NEW_FILENAME = "New_Filename";

    /**
     * Ключ первого файла в дисковом хранилище.
     */
    private static final String STORAGE_KEY_1 = "storage-key-1";

    /**
     * Содержимое первого файла.
     */
    private static final byte[] FILE_CONTENT_1 = FILENAME_1.getBytes();

    /**
     * Первый файл, принадлежит первому пользователю.
     */
    private static final File FILE_1 = new File(1L, FILENAME_1, LocalDateTime.now(), 100L, STORAGE_KEY_1, USER_1);

    /**
     * Загружаемый файл для тестов.
     */
    private static final MultipartFile MULTIPART_FILE = new MockMultipartFile(FILENAME_2, FILENAME_2.getBytes());

    /**
     * Запрос на переименование с новым именем.
     */
    private static final RequestEditFileName REQUEST_EDIT_FILE_NAME = new RequestEditFileName(NEW_FILENAME);

    /**
     * Запрос на переименование с повторяющимся именем.
     */
    private static final RequestEditFileName REQUEST_EDIT_FILE_NAME_REPEAT = new RequestEditFileName(FILENAME_1);

    /**
     * Ожидаемый список файлов.
     */
    private static final List<ResponseFile> RESPONSE_FILE_LIST =
            List.of(new ResponseFile(FILENAME_1, 100L), new ResponseFile(FILENAME_2, 200L));

    /**
     * Корректный лимит списка файлов.
     */
    private static final Integer LIMIT = 100;

    /**
     * Лимит со значением null.
     */
    private static final Integer LIMIT_NULL = null;

    /**
     * Отрицательный лимит списка файлов.
     */
    private static final Integer LIMIT_NEGATIVE = -1;

    @InjectMocks
    private FileService fileService;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private AuthRepository authRepository;

    @Mock
    private DiskFileStorage diskFileStorage;

    /**
     * Подготавливает общий стаб авторизации для большинства тестов.
     * Стаб помечен lenient, так как тесты без авторизации его не используют.
     */
    @BeforeEach
    void setUp() {
        Mockito.lenient().when(authRepository.getAuthenticationUserByToken(TOKEN_BODY)).thenReturn(USER_1);
    }

    /**
     * Проверяет успешную загрузку файла.
     */
    @Test
    void uploadFile() throws IOException {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_2)).thenReturn(false);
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
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_1)).thenReturn(true);
        assertThrows(ErrorInputData.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_1, MULTIPART_FILE));
    }

    /**
     * Проверяет исключение при ошибке записи файла на диск.
     */
    @Test
    void uploadFileStorageException() throws IOException {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_2)).thenReturn(false);
        Mockito.doThrow(new IOException("Disk error")).when(diskFileStorage).save(Mockito.anyString(), Mockito.any(InputStream.class));
        assertThrows(ErrorUploadFile.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_2, MULTIPART_FILE));
    }

    /**
     * Проверяет исключение при нарушении уникальности имени при параллельной загрузке.
     */
    @Test
    void uploadFileDbDuplicateException() throws IOException {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_2)).thenReturn(false);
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
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_2)).thenReturn(false);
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
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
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
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        Mockito.when(fileRepository.deleteByUserAndFilename(USER_1, FILENAME_1)).thenReturn(1);
        Mockito.doThrow(new IOException("Disk error")).when(diskFileStorage).delete(STORAGE_KEY_1);
        assertThrows(ErrorDeleteFile.class, () -> fileService.deleteFile(BEARER_TOKEN, FILENAME_1));
    }

    /**
     * Проверяет успешное скачивание файла.
     */
    @Test
    void downloadFile() throws IOException {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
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
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        Mockito.when(diskFileStorage.read(STORAGE_KEY_1)).thenThrow(new IOException("Disk error"));
        assertThrows(ErrorUploadFile.class, () -> fileService.downloadFile(BEARER_TOKEN, FILENAME_1));
    }

    /**
     * Проверяет успешное переименование файла.
     */
    @Test
    void editFileName() throws IOException {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_1)).thenReturn(true);
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, NEW_FILENAME)).thenReturn(false);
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
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_1)).thenReturn(true);
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, NEW_FILENAME)).thenReturn(true);
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    /**
     * Проверяет исключение при нарушении уникальности имени при параллельном переименовании.
     */
    @Test
    void editFileNameDbDuplicateException() {
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, FILENAME_1)).thenReturn(true);
        Mockito.when(fileRepository.existsByUserAndFilename(USER_1, NEW_FILENAME)).thenReturn(false);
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
