package com.example.cloudstoragefiles.controllers;

import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.services.FileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Контроллер операций с файлами пользователя в хранилище.
 */
@RestController
public class FileStorageController {

    private final FileService fileService;

    public FileStorageController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * Загружает файл пользователя в хранилище.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла из параметров запроса.
     * @param file содержимое файла из multipart-формы.
     * @return сообщение об успешной загрузке.
     */
    @PostMapping("/file")
    public ResponseEntity<String> uploadFile(@RequestHeader("auth-token") String authToken,
                                             @RequestParam("filename") String filename,
                                             @RequestParam("file") MultipartFile file) {
        fileService.uploadFile(authToken, filename, file);
        return ResponseEntity.ok("Success upload");
    }

    /**
     * Удаляет файл пользователя из хранилища.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла из параметров запроса.
     * @return сообщение об успешном удалении.
     */
    @DeleteMapping("/file")
    public ResponseEntity<String> deleteFile(@RequestHeader("auth-token") String authToken,
                                             @RequestParam("filename") String filename) {
        fileService.deleteFile(authToken, filename);
        return ResponseEntity.ok("Success delete");
    }

    /**
     * Скачивает содержимое файла пользователя.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename имя файла из параметров запроса.
     * @return массив байтов с содержимым файла.
     */
    @GetMapping("/file")
    public ResponseEntity<byte[]> downloadFile(@RequestHeader("auth-token") String authToken,
                                               @RequestParam("filename") String filename) {
        return ResponseEntity.ok(fileService.downloadFile(authToken, filename));
    }

    /**
     * Переименовывает файл пользователя.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param filename текущее имя файла из параметров запроса.
     * @param requestEditFileName новое имя файла в теле запроса.
     * @return сообщение об успешном переименовании.
     */
    @PutMapping("/file")
    public ResponseEntity<String> editFile(@RequestHeader("auth-token") String authToken,
                                           @RequestParam("filename") String filename,
                                           @RequestBody RequestEditFileName requestEditFileName) {
        fileService.editFileName(authToken, filename, requestEditFileName);
        return ResponseEntity.ok("Edit file name");
    }

    /**
     * Возвращает список файлов пользователя.
     *
     * @param authToken JWT-токен из заголовка auth-token.
     * @param limit максимальное количество файлов в списке.
     * @return список имен и размеров файлов.
     */
    @GetMapping("/list")
    public ResponseEntity<List<ResponseFile>> getAllFiles(
            @RequestHeader("auth-token") String authToken,
            @RequestParam("limit") Integer limit) {
        return ResponseEntity.ok(fileService.getAllFiles(authToken, limit));
    }
}
