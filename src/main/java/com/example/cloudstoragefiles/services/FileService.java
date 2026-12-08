package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.FileRepository;
import com.example.cloudstoragefiles.storage.DiskFileStorage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataAccessException;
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
     * Повторная загрузка файла с тем же именем запрещена.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла.
     * @param multipartFile содержимое файла.
     */
    public void uploadFile(String authToken, String filename, MultipartFile multipartFile) {
        User user = getAuthorizedUser(authToken);
        if (StringUtils.isBlank(filename) || multipartFile == null || multipartFile.isEmpty()) {
            throw new ErrorInputData();
        }
        if (fileRepository.findByUserAndFilename(user, filename) != null) {
            throw new ErrorInputData();
        }
        String storageKey = UUID.randomUUID().toString();
        try {
            diskFileStorage.save(storageKey, multipartFile.getInputStream());
        } catch (IOException e) {
            throw new ErrorInputData();
        }
        File uploadFile = new File(filename, LocalDateTime.now(), multipartFile.getSize(), storageKey, user);
        fileRepository.save(uploadFile);
    }

    /**
     * Удаляет файл пользователя из хранилища и запись о нем из базы данных.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла.
     */
    public void deleteFile(String authToken, String filename) {
        User user = getAuthorizedUser(authToken);
        if (StringUtils.isBlank(filename)) {
            throw new ErrorInputData();
        }
        File file = fileRepository.findByUserAndFilename(user, filename);
        if (file == null) {
            throw new ErrorDeleteFile();
        }
        try {
            diskFileStorage.delete(file.getStorageKey());
        } catch (IOException e) {
            throw new ErrorDeleteFile();
        }
        fileRepository.deleteByUserAndFilename(user, filename);
    }

    /**
     * Скачивает содержимое файла пользователя с диска.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла.
     * @return массив байтов с содержимым файла.
     */
    public byte[] downloadFile(String authToken, String filename) {
        User user = getAuthorizedUser(authToken);
        File file = fileRepository.findByUserAndFilename(user, filename);
        if (file == null) {
            throw new ErrorInputData();
        }
        try {
            return diskFileStorage.read(file.getStorageKey());
        } catch (IOException e) {
            throw new ErrorUploadFile();
        }
    }

    /**
     * Переименовывает файл пользователя.
     * Новое имя обязано отличаться от старого и не совпадать с существующими именами.
     * Файл на диске при этом не изменяется, так как хранится под собственным ключом.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename текущее имя файла.
     * @param requestEditFileName запрос с новым именем файла.
     */
    public void editFileName(String authToken, String filename, RequestEditFileName requestEditFileName) {
        User user = getAuthorizedUser(authToken);
        String newFilename = requestEditFileName == null ? null : requestEditFileName.getFilename();
        if (StringUtils.isAnyBlank(filename, newFilename)) {
            throw new ErrorInputData();
        }
        if (filename.equals(newFilename)) {
            throw new ErrorInputData();
        }
        if (fileRepository.findByUserAndFilename(user, filename) == null) {
            throw new ErrorInputData();
        }
        if (fileRepository.findByUserAndFilename(user, newFilename) != null) {
            throw new ErrorInputData();
        }
        int updatedCount = fileRepository.setNewFilenameByUserAndFilename(newFilename, user, filename);
        if (updatedCount == 0) {
            throw new ErrorInputData();
        }
    }

    /**
     * Возвращает список файлов пользователя с именами и размерами.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param limit максимальное количество файлов в списке.
     * @return список файлов пользователя.
     */
    public List<ResponseFile> getAllFiles(String authToken, Integer limit) {
        User user = getAuthorizedUser(authToken);
        if (limit == null || limit <= 0) {
            throw new ErrorInputData();
        }
        try {
            return fileRepository.findAllByUser(user, PageRequest.of(0, limit)).getContent();
        } catch (DataAccessException e) {
            throw new ErrorGettingFileList();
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
            throw new ErrorUnauthorized();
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
}
