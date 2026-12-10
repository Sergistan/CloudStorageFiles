package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.FileRepository;
import com.example.cloudstoragefiles.storage.DiskFileStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Сервис операций с файлами пользователя.
 * Метаданные файлов хранятся в базе данных, а содержимое на диске.
 */
@Slf4j
@Service
@Transactional
public class FileService {

    private final AuthRepository authRepository;
    private final FileRepository fileRepository;
    private final DiskFileStorage diskFileStorage;

    public FileService(AuthRepository authRepository, FileRepository fileRepository, DiskFileStorage diskFileStorage) {
        this.authRepository = authRepository;
        this.fileRepository = fileRepository;
        this.diskFileStorage = diskFileStorage;
    }

    /**
     * Загружает файл пользователя в хранилище.
     * Содержимое сохраняется на диск под уникальным ключом, а метаданные в базу данных.
     * Повторная загрузка файла с тем же именем запрещена. При ошибке сохранения
     * метаданных файл удаляется с диска, чтобы не оставлять файлов-сирот.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла.
     * @param multipartFile содержимое файла.
     */
    public void uploadFile(String authToken, String filename, MultipartFile multipartFile) {
        User user = getAuthorizedUser(authToken);
        if (StringUtils.isBlank(filename) || multipartFile == null || multipartFile.isEmpty()) {
            throw new ErrorInputData("Пустое имя файла или отсутствует содержимое файла");
        }
        if (fileRepository.existsByUserAndFilename(user, filename)) {
            throw new ErrorInputData("Файл с именем " + filename + " уже существует у пользователя " + user.getUsername());
        }
        String storageKey = UUID.randomUUID().toString();
        try {
            diskFileStorage.save(storageKey, multipartFile.getInputStream());
        } catch (IOException e) {
            throw new ErrorUploadFile("Ошибка записи файла " + filename + " на диск");
        }
        File uploadFile = new File(filename, LocalDateTime.now(), multipartFile.getSize(), storageKey, user);
        try {
            fileRepository.save(uploadFile);
        } catch (DataIntegrityViolationException e) {
            removeQuietly(storageKey);
            throw new ErrorInputData("Файл с именем " + filename + " уже существует у пользователя " + user.getUsername());
        } catch (DataAccessException e) {
            removeQuietly(storageKey);
            throw new ErrorUploadFile("Ошибка записи метаданных файла " + filename + " в базу данных");
        }
    }

    /**
     * Удаляет файл пользователя из хранилища и запись о нем из базы данных.
     * Сначала удаляется запись в базе данных, и только затем файл с диска:
     * при ошибке удаления с диска транзакция откатывается и запись сохраняется,
     * поэтому запись и файл на диске не расходятся.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла.
     */
    public void deleteFile(String authToken, String filename) {
        User user = getAuthorizedUser(authToken);
        if (StringUtils.isBlank(filename)) {
            throw new ErrorInputData("Пустое имя файла");
        }
        File file = fileRepository.findByUserAndFilename(user, filename);
        if (file == null) {
            throw new ErrorDeleteFile("Файл с именем " + filename + " не найден у пользователя " + user.getUsername());
        }
        int deletedCount = fileRepository.deleteByUserAndFilename(user, filename);
        if (deletedCount == 0) {
            throw new ErrorDeleteFile("Файл с именем " + filename + " не найден у пользователя " + user.getUsername());
        }
        try {
            diskFileStorage.delete(file.getStorageKey());
        } catch (IOException e) {
            throw new ErrorDeleteFile("Ошибка удаления файла " + filename + " с диска");
        }
    }

    /**
     * Скачивает содержимое файла пользователя с диска.
     * Операция только читает данные, поэтому выполняется в транзакции на чтение.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла.
     * @return массив байтов с содержимым файла.
     */
    @Transactional(readOnly = true)
    public byte[] downloadFile(String authToken, String filename) {
        User user = getAuthorizedUser(authToken);
        File file = fileRepository.findByUserAndFilename(user, filename);
        if (file == null) {
            throw new ErrorInputData("Файл с именем " + filename + " не найден у пользователя " + user.getUsername());
        }
        try {
            return diskFileStorage.read(file.getStorageKey());
        } catch (IOException e) {
            throw new ErrorUploadFile("Ошибка чтения файла " + filename + " с диска");
        }
    }

    /**
     * Переименовывает файл пользователя.
     * Новое имя обязано отличаться от старого и не совпадать с существующими именами.
     * Файл на диске при этом не изменяется, так как хранится под собственным ключом.
     * Нарушение уникальности из-за параллельного запроса перехватывается
     * и преобразуется в ошибку входных данных.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename текущее имя файла.
     * @param requestEditFileName запрос с новым именем файла.
     */
    public void editFileName(String authToken, String filename, RequestEditFileName requestEditFileName) {
        User user = getAuthorizedUser(authToken);
        String newFilename = requestEditFileName == null ? null : requestEditFileName.getFilename();
        if (StringUtils.isAnyBlank(filename, newFilename)) {
            throw new ErrorInputData("Пустое текущее или новое имя файла");
        }
        if (filename.equals(newFilename)) {
            throw new ErrorInputData("Новое имя файла совпадает с текущим: " + filename);
        }
        if (!fileRepository.existsByUserAndFilename(user, filename)) {
            throw new ErrorInputData("Файл с именем " + filename + " не найден у пользователя " + user.getUsername());
        }
        if (fileRepository.existsByUserAndFilename(user, newFilename)) {
            throw new ErrorInputData("Имя " + newFilename + " уже занято у пользователя " + user.getUsername());
        }
        int updatedCount;
        try {
            updatedCount = fileRepository.setNewFilenameByUserAndFilename(newFilename, user, filename);
        } catch (DataIntegrityViolationException e) {
            throw new ErrorInputData("Имя " + newFilename + " уже занято у пользователя " + user.getUsername());
        }
        if (updatedCount == 0) {
            throw new ErrorInputData("Файл с именем " + filename + " не найден у пользователя " + user.getUsername());
        }
    }

    /**
     * Возвращает список файлов пользователя с именами и размерами.
     * Выборка ограничивается лимитом непосредственно в SQL-запросе.
     * Операция только читает данные, поэтому выполняется в транзакции на чтение.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param limit максимальное количество файлов в списке.
     * @return список файлов пользователя.
     */
    @Transactional(readOnly = true)
    public List<ResponseFile> getAllFiles(String authToken, Integer limit) {
        User user = getAuthorizedUser(authToken);
        if (limit == null || limit <= 0) {
            throw new ErrorInputData("Некорректный лимит списка файлов: " + limit);
        }
        try {
            return fileRepository.findAllByUser(user, PageRequest.of(0, limit));
        } catch (DataAccessException e) {
            throw new ErrorGettingFileList("Ошибка чтения списка файлов пользователя " + user.getUsername());
        }
    }

    /**
     * Получает пользователя по токену и проверяет его авторизацию.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @return авторизованный пользователь.
     */
    private User getAuthorizedUser(String authToken) {
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized("Токен не зарегистрирован или передан без префикса Bearer");
        }
        return user;
    }

    /**
     * Ищет пользователя в хранилище активных токенов.
     *
     * @param authToken JWT-токен с префиксом Bearer.
     * @return пользователь или null, если токен не зарегистрирован.
     */
    private User getUserByToken(String authToken) {
        if (authToken != null && authToken.startsWith("Bearer ")) {
            String tokenWithoutBearer = authToken.substring(7);
            return authRepository.getAuthenticationUserByToken(tokenWithoutBearer);
        }
        return null;
    }

    /**
     * Удаляет файл с диска, проглатывая ошибку удаления.
     * Используется для очистки при откате уже сохраненного содержимого,
     * когда исходная ошибка важнее ошибки очистки.
     *
     * @param storageKey ключ файла в дисковом хранилище.
     */
    private void removeQuietly(String storageKey) {
        try {
            diskFileStorage.delete(storageKey);
        } catch (IOException e) {
            log.warn("Не удалось удалить файл с ключом {} с диска", storageKey);
        }
    }
}
