package com.example.cloudstoragefiles;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Интеграционные тесты приложения через реальные http-запросы.
 * База данных поднимается в контейнере через Testcontainers,
 * а файлы сохраняются во временный каталог на диске.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CloudStorageFilesApplicationTests {

    /**
     * Тип http-ответа с текстовым телом.
     */
    private static final ParameterizedTypeReference<String> TEXT_RESPONSE = new ParameterizedTypeReference<>() {
    };

    /**
     * Тип http-ответа с одиночным JSON-объектом.
     */
    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT_RESPONSE = new ParameterizedTypeReference<>() {
    };

    /**
     * Тип http-ответа со списком JSON-объектов.
     */
    private static final ParameterizedTypeReference<List<Map<String, Object>>> JSON_ARRAY_RESPONSE = new ParameterizedTypeReference<>() {
    };

    /**
     * Логин стартового пользователя.
     */
    private static final String LOGIN = "user1@ya.ru";

    /**
     * Пароль стартового пользователя.
     */
    private static final String PASSWORD = "111";

    /**
     * Лимит запроса списка файлов.
     */
    private static final int FILES_LIMIT = 10;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @TempDir
    static Path storageDirectory;

    @Autowired
    private TestRestTemplate restTemplate;

    /**
     * Направляет дисковое хранилище файлов во временный каталог теста.
     *
     * @param registry реестр динамических свойств теста.
     */
    @DynamicPropertySource
    static void storageProperties(DynamicPropertyRegistry registry) {
        registry.add("storage.path", () -> storageDirectory.toString());
    }

    /**
     * Отправляет запрос на вход с учетными данными пользователя.
     *
     * @param login логин пользователя.
     * @param password пароль пользователя.
     * @return ответ сервера с JSON-телом.
     */
    private ResponseEntity<Map<String, Object>> postLogin(String login, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", login, "password", password), headers);

        return restTemplate.exchange("/login", HttpMethod.POST, request, JSON_OBJECT_RESPONSE);
    }

    /**
     * Выполняет вход стартового пользователя и возвращает JWT-токен.
     *
     * @return JWT-токен.
     */
    private String loginAndGetToken() {
        ResponseEntity<Map<String, Object>> response = postLogin(LOGIN, PASSWORD);

        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        return response.getBody().get("auth-token").toString();
    }

    /**
     * Собирает http-заголовки с токеном авторизации.
     *
     * @param token JWT-токен.
     * @param contentType тип содержимого запроса или null.
     * @return заголовки запроса.
     */
    private HttpHeaders authHeaders(String token, MediaType contentType) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + token);
        if (contentType != null) {
            headers.setContentType(contentType);
        }
        return headers;
    }

    /**
     * Собирает запрос без тела с токеном авторизации.
     *
     * @param token JWT-токен.
     * @return запрос с заголовками авторизации.
     */
    private HttpEntity<Void> authRequest(String token) {
        return new HttpEntity<>(authHeaders(token, null));
    }

    /**
     * Загружает файл в хранилище от имени пользователя.
     *
     * @param token JWT-токен.
     * @param filename имя файла.
     * @param content содержимое файла.
     * @param responseType тип ожидаемого тела ответа.
     * @param <T> тип тела ответа.
     * @return ответ сервера.
     */
    private <T> ResponseEntity<T> uploadFile(String token, String filename, String content, ParameterizedTypeReference<T> responseType) {
        ByteArrayResource filePart = new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8)) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", filePart);

        HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, authHeaders(token, MediaType.MULTIPART_FORM_DATA));
        return restTemplate.exchange("/file?filename=" + filename, HttpMethod.POST, request, responseType);
    }

    /**
     * Запрашивает список файлов пользователя.
     *
     * @param token JWT-токен.
     * @return список файлов с именами и размерами.
     */
    private List<Map<String, Object>> getFileList(String token) {
        ResponseEntity<List<Map<String, Object>>> response =
                restTemplate.exchange("/list?limit=" + FILES_LIMIT, HttpMethod.GET, authRequest(token), JSON_ARRAY_RESPONSE);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        return response.getBody();
    }

    /**
     * Проверяет успешный вход стартового пользователя.
     */
    @Test
    void loginWithValidCredentials() {
        String token = loginAndGetToken();
        Assertions.assertFalse(token.isEmpty());
    }

    /**
     * Проверяет ответ 400 при входе с неверным паролем.
     */
    @Test
    void loginWithInvalidCredentials() {
        ResponseEntity<Map<String, Object>> response = postLogin("user1@ya.ru", "wrong");

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("Error Bad Credentials", response.getBody().get("message"));
    }

    /**
     * Проверяет ответ 400 при входе с неизвестным логином.
     */
    @Test
    void loginWithUnknownUser() {
        ResponseEntity<Map<String, Object>> response = postLogin("nobody@ya.ru", "111");

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    /**
     * Проверяет ответ 401 при запросе без токена.
     */
    @Test
    void unauthorizedRequestWithoutToken() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange("/list?limit=" + FILES_LIMIT, HttpMethod.GET, null, JSON_OBJECT_RESPONSE);

        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        Assertions.assertEquals("Error Unauthorized", response.getBody().get("message"));
    }

    /**
     * Проверяет полный жизненный цикл файла от загрузки до удаления.
     */
    @Test
    void fullFileLifecycle() {
        String token = loginAndGetToken();

        ResponseEntity<String> uploadResponse = uploadFile(token, "lifecycle.txt", "hello", TEXT_RESPONSE);
        Assertions.assertEquals(HttpStatus.OK, uploadResponse.getStatusCode());

        List<Map<String, Object>> files = getFileList(token);
        Assertions.assertTrue(files.stream().anyMatch(f -> "lifecycle.txt".equals(f.get("filename"))));

        HttpEntity<Map<String, String>> renameRequest =
                new HttpEntity<>(Map.of("filename", "lifecycle_renamed.txt"), authHeaders(token, MediaType.APPLICATION_JSON));
        ResponseEntity<String> renameResponse =
                restTemplate.exchange("/file?filename=lifecycle.txt", HttpMethod.PUT, renameRequest, String.class);
        Assertions.assertEquals(HttpStatus.OK, renameResponse.getStatusCode());

        files = getFileList(token);
        Assertions.assertTrue(files.stream().anyMatch(f -> "lifecycle_renamed.txt".equals(f.get("filename"))));
        Assertions.assertFalse(files.stream().anyMatch(f -> "lifecycle.txt".equals(f.get("filename"))));

        ResponseEntity<byte[]> downloadResponse =
                restTemplate.exchange("/file?filename=lifecycle_renamed.txt", HttpMethod.GET, authRequest(token), byte[].class);
        Assertions.assertEquals(HttpStatus.OK, downloadResponse.getStatusCode());
        Assertions.assertNotNull(downloadResponse.getBody());
        Assertions.assertEquals("hello", new String(downloadResponse.getBody(), StandardCharsets.UTF_8));

        ResponseEntity<String> deleteResponse =
                restTemplate.exchange("/file?filename=lifecycle_renamed.txt", HttpMethod.DELETE, authRequest(token), String.class);
        Assertions.assertEquals(HttpStatus.OK, deleteResponse.getStatusCode());

        files = getFileList(token);
        Assertions.assertFalse(files.stream().anyMatch(f -> "lifecycle_renamed.txt".equals(f.get("filename"))));
    }

    /**
     * Проверяет ответ 400 при повторной загрузке файла с тем же именем.
     */
    @Test
    void uploadDuplicateFileReturnsError() {
        String token = loginAndGetToken();

        ResponseEntity<String> first = uploadFile(token, "duplicate.txt", "data", TEXT_RESPONSE);
        Assertions.assertEquals(HttpStatus.OK, first.getStatusCode());

        ResponseEntity<Map<String, Object>> second = uploadFile(token, "duplicate.txt", "data2", JSON_OBJECT_RESPONSE);
        Assertions.assertEquals(HttpStatus.BAD_REQUEST, second.getStatusCode());
        Assertions.assertNotNull(second.getBody());
        Assertions.assertEquals("Error Input Data", second.getBody().get("message"));

        ResponseEntity<String> deleteResponse =
                restTemplate.exchange("/file?filename=duplicate.txt", HttpMethod.DELETE, authRequest(token), String.class);
        Assertions.assertEquals(HttpStatus.OK, deleteResponse.getStatusCode());
    }

    /**
     * Проверяет, что после выхода токен перестает действовать.
     */
    @Test
    void logoutInvalidatesToken() {
        String token = loginAndGetToken();

        ResponseEntity<String> logoutResponse = restTemplate.exchange("/logout", HttpMethod.POST, authRequest(token), String.class);
        Assertions.assertEquals(HttpStatus.OK, logoutResponse.getStatusCode());

        ResponseEntity<Map<String, Object>> listResponse = restTemplate.exchange("/list?limit=" + FILES_LIMIT, HttpMethod.GET, authRequest(token), JSON_OBJECT_RESPONSE);
        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, listResponse.getStatusCode());
    }
}
