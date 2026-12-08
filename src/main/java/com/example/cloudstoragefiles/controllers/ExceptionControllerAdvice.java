package com.example.cloudstoragefiles.controllers;

import com.example.cloudstoragefiles.config.ErrorIdGenerator;
import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.response.ResponseError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class ExceptionControllerAdvice {

    private final ErrorIdGenerator errorIdGenerator;

    public ExceptionControllerAdvice(ErrorIdGenerator errorIdGenerator) {
        this.errorIdGenerator = errorIdGenerator;
    }

    @ExceptionHandler(ErrorBadCredentials.class)
    public ResponseEntity<ResponseError> handlerBadCredentials(ErrorBadCredentials e) {
        log.error("Bad credentials: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Bad Credentials");
    }

    @ExceptionHandler(ErrorUnauthorized.class)
    public ResponseEntity<ResponseError> handlerErrorUnauthorized(ErrorUnauthorized e) {
        log.error("Unauthorized: {}", e.getMessage());
        return error(HttpStatus.UNAUTHORIZED, "Error Unauthorized");
    }

    @ExceptionHandler(ErrorInputData.class)
    public ResponseEntity<ResponseError> handlerErrorInputData(ErrorInputData e) {
        log.error("Input data error: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    @ExceptionHandler(ErrorDeleteFile.class)
    public ResponseEntity<ResponseError> handlerDeleteFile(ErrorDeleteFile e) {
        log.error("Delete file error: {}", e.getMessage());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error Delete File");
    }

    @ExceptionHandler(ErrorUploadFile.class)
    public ResponseEntity<ResponseError> handlerUploadFile(ErrorUploadFile e) {
        log.error("Upload file error: {}", e.getMessage());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error Upload File");
    }

    @ExceptionHandler(ErrorGettingFileList.class)
    public ResponseEntity<ResponseError> handlerGettingFileList(ErrorGettingFileList e) {
        log.error("Getting file list error: {}", e.getMessage());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error Getting File List");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ResponseError> handlerMaxUploadSize(MaxUploadSizeExceededException e) {
        log.error("File too large: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseError> handlerValidation(MethodArgumentNotValidException e) {
        log.error("Validation error: {}", e.getMessage());
        return error(HttpStatus.BAD_REQUEST, "Error Input Data");
    }

    private ResponseEntity<ResponseError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ResponseError(message, errorIdGenerator.nextId()));
    }
}
