package com.example.cloudstoragefiles.controllers;

import com.example.cloudstoragefiles.exceptions.ErrorDeleteFile;
import com.example.cloudstoragefiles.exceptions.ErrorIdGenerator;
import com.example.cloudstoragefiles.exceptions.ErrorInputData;
import com.example.cloudstoragefiles.exceptions.ErrorUnauthorized;
import com.example.cloudstoragefiles.exceptions.ErrorUploadFile;
import com.example.cloudstoragefiles.jwt.JWTFilter;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.services.FileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Тесты слоя контроллера операций с файлами без фильтров безопасности.
 * Сервис подменяется заглушкой, обработка ошибок проверяется через реальный ExceptionControllerAdvice.
 */
@WebMvcTest(FileStorageController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ErrorIdGenerator.class)
class FileStorageControllerTest {

    private static final String AUTH_TOKEN = "Bearer token";
    private static final String FILENAME = "test.txt";
    private static final byte[] CONTENT = "file content".getBytes(StandardCharsets.UTF_8);

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileService fileService;

    @MockBean
    private JWTFilter jwtFilter;

    /**
     * Проверяет успешную загрузку файла.
     */
    @Test
    void uploadFile() throws Exception {
        mockMvc.perform(multipart("/file")
                        .file(new MockMultipartFile("file", FILENAME, MediaType.TEXT_PLAIN_VALUE, CONTENT))
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().string("Success upload"));
    }

    /**
     * Проверяет ответ 400 при ошибке входных данных загрузки.
     */
    @Test
    void uploadFileInputDataError() throws Exception {
        doThrow(new ErrorInputData("Файл уже существует")).when(fileService).uploadFile(any(), any(), any());
        mockMvc.perform(multipart("/file")
                        .file(new MockMultipartFile("file", FILENAME, MediaType.TEXT_PLAIN_VALUE, CONTENT))
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error Input Data"))
                .andExpect(jsonPath("$.id").exists());
    }

    /**
     * Проверяет успешное удаление файла.
     */
    @Test
    void deleteFile() throws Exception {
        mockMvc.perform(delete("/file")
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().string("Success delete"));
    }

    /**
     * Проверяет ответ 500 при ошибке удаления файла.
     */
    @Test
    void deleteFileError() throws Exception {
        doThrow(new ErrorDeleteFile("Файл не найден")).when(fileService).deleteFile(any(), any());
        mockMvc.perform(delete("/file")
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error Delete File"));
    }

    /**
     * Проверяет успешное скачивание файла с возвратом содержимого.
     */
    @Test
    void downloadFile() throws Exception {
        when(fileService.downloadFile(any(), any())).thenReturn(CONTENT);
        mockMvc.perform(get("/file")
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().bytes(CONTENT));
    }

    /**
     * Проверяет ответ 500 при ошибке чтения файла с диска.
     */
    @Test
    void downloadFileError() throws Exception {
        when(fileService.downloadFile(any(), any())).thenThrow(new ErrorUploadFile("Ошибка чтения файла"));
        mockMvc.perform(get("/file")
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error Upload File"));
    }

    /**
     * Проверяет успешное переименование файла.
     */
    @Test
    void editFile() throws Exception {
        mockMvc.perform(put("/file")
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"filename\":\"renamed.txt\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("Edit file name"));
    }

    /**
     * Проверяет ответ 401 при переименовании без авторизации.
     */
    @Test
    void editFileUnauthorized() throws Exception {
        doThrow(new ErrorUnauthorized("Токен не зарегистрирован")).when(fileService).editFileName(any(), any(), any());
        mockMvc.perform(put("/file")
                        .param("filename", FILENAME)
                        .header("auth-token", AUTH_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"filename\":\"renamed.txt\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Error Unauthorized"));
    }

    /**
     * Проверяет успешное получение списка файлов.
     */
    @Test
    void getAllFiles() throws Exception {
        when(fileService.getAllFiles(any(), any())).thenReturn(List.of(new ResponseFile(FILENAME, CONTENT.length)));
        mockMvc.perform(get("/list")
                        .param("limit", "3")
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filename").value(FILENAME))
                .andExpect(jsonPath("$[0].size").value(CONTENT.length));
    }

    /**
     * Проверяет ответ 400 при запросе списка без параметра limit.
     */
    @Test
    void getAllFilesWithoutLimit() throws Exception {
        mockMvc.perform(get("/list")
                        .header("auth-token", AUTH_TOKEN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error Input Data"));
    }
}
