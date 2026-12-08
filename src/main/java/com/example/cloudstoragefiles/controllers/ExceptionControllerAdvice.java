package com.example.cloudstoragefiles.controllers;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.response.ResponseError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Глобальный обработчик исключений.
 * Преобразует исключения сервисов в JSON-ответы с ошибками в формате спецификации.
 * Клиентские ошибки 4xx логируются уровнем warn, серверные 5xx — уровнем error.
 */
@Slf4j
@RestControllerAdvice
public class ExceptionControllerAdvice {

    private final ErrorIdGenerator errorIdGenerator;

    public ExceptionControllerAdvice(ErrorIdGenerator errorIdGenerator) {
        this.errorIdGenerator = errorIdGenerator;
    }

    /**
     * Обрабатывает ошибку неверных учетных данных при входе.
     *
     * @param e исключение ErrorBadCredentials.
     * @return ответ с кодом 400.
     */
    @ExceptionHandler(ErrorBadCredentials.class)
    public ResponseEntity<ResponseError> handlerBadCredentials(ErrorBadCredentials e) {
        log.warn("Ошибка входа: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Bad Credentials");
    }

    /**
     * Обрабатывает ошибку отсутствия или недействительности авторизации.
     *
     * @param e исключение ErrorUnauthorized.
     * @return ответ с кодом 401.
     */
    @ExceptionHandler(ErrorUnauthorized.class)
    public ResponseEntity<ResponseError> handlerErrorUnauthorized(ErrorUnauthorized e) {
        log.warn("Ошибка авторизации: {}", e.getMessage());
        return error(HttpStatus.UNAUTHORIZED, "Error Unauthorized");
    }

    /**
     * Обрабатывает ошибку входных данных запроса.
     *
     * @param e исключение ErrorInputData.
     * @return ответ с кодом 400.
     */
    @ExceptionHandler(ErrorInputData.class)
    public ResponseEntity<ResponseError> handlerErrorInputData(ErrorInputData e) {
        log.warn("Ошибка входных данных: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    /**
     * Обрабатывает ошибку удаления файла.
     *
     * @param e исключение ErrorDeleteFile.
     * @return ответ с кодом 500.
     */
    @ExceptionHandler(ErrorDeleteFile.class)
    public ResponseEntity<ResponseError> handlerDeleteFile(ErrorDeleteFile e) {
        log.error("Ошибка удаления файла: {}", e.getMessage());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error Delete File");
    }

    /**
     * Обрабатывает ошибку загрузки и скачивания файла.
     *
     * @param e исключение ErrorUploadFile.
     * @return ответ с кодом 500.
     */
    @ExceptionHandler(ErrorUploadFile.class)
    public ResponseEntity<ResponseError> handlerUploadFile(ErrorUploadFile e) {
        log.error("Ошибка загрузки файла: {}", e.getMessage());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error Upload File");
    }

    /**
     * Обрабатывает ошибку получения списка файлов.
     *
     * @param e исключение ErrorGettingFileList.
     * @return ответ с кодом 500.
     */
    @ExceptionHandler(ErrorGettingFileList.class)
    public ResponseEntity<ResponseError> handlerGettingFileList(ErrorGettingFileList e) {
        log.error("Ошибка получения списка файлов: {}", e.getMessage());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error Getting File List");
    }

    /**
     * Обрабатывает превышение максимального размера загружаемого файла.
     *
     * @param e исключение MaxUploadSizeExceededException.
     * @return ответ с кодом 400.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ResponseError> handlerMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("Размер файла превышает допустимый: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    /**
     * Обрабатывает ошибку валидации тела запроса.
     *
     * @param e исключение MethodArgumentNotValidException.
     * @return ответ с кодом 400.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseError> handlerValidation(MethodArgumentNotValidException e) {
        log.warn("Ошибка валидации запроса: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    /**
     * Обрабатывает некорректные параметры или тело запроса:
     * отсутствующие параметры, неверный тип параметра, нечитаемое тело.
     *
     * @param e исключение нарушения формата запроса.
     * @return ответ с кодом 400.
     */
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ResponseError> handlerMalformedRequest(Exception e) {
        log.warn("Некорректный формат запроса: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    /**
     * Формирует ответ с ошибкой в формате спецификации.
     *
     * @param status http-код статуса ответа.
     * @param message текст сообщения об ошибке.
     * @return ответ с телом ResponseError.
     */
    private ResponseEntity<ResponseError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ResponseError(message, errorIdGenerator.nextId()));
    }
}
