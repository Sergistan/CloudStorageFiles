package com.example.cloudstoragefiles;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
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
     * Выполняет вход пользователя и возвращает JWT-токен.
     *
     * @param login логин пользователя.
     * @param password пароль пользователя.
     * @return JWT-токен.
     */
    private String loginAndGetToken(String login, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", login, "password", password), headers);

        ResponseEntity<Map> response = restTemplate.exchange("/login", HttpMethod.POST, request, Map.class);

        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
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
     * @param responseType класс ожидаемого тела ответа.
     * @param <T> тип тела ответа.
     * @return ответ сервера.
     */
    private <T> ResponseEntity<T> uploadFile(String token, String filename, String content, Class<T> responseType) {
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
     * @param limit максимальное количество файлов.
     * @return список файлов с именами и размерами.
     */
    private List<Map<String, Object>> getFileList(String token, int limit) {
        ResponseEntity<List> response = restTemplate.exchange("/list?limit=" + limit, HttpMethod.GET, authRequest(token), List.class);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    /**
     * Проверяет успешный вход стартового пользователя.
     */
    @Test
    void loginWithValidCredentials() {
        String token = loginAndGetToken("user1@ya.ru", "111");
        Assertions.assertFalse(token.isEmpty());
    }

    /**
     * Проверяет ответ 400 при входе с неверным паролем.
     */
    @Test
    void loginWithInvalidCredentials() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", "user1@ya.ru", "password", "wrong"), headers);

        ResponseEntity<Map> response = restTemplate.exchange("/login", HttpMethod.POST, request, Map.class);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Assertions.assertEquals("Error Bad Credentials", response.getBody().get("message"));
    }

    /**
     * Проверяет ответ 400 при входе с неизвестным логином.
     */
    @Test
    void loginWithUnknownUser() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", "nobody@ya.ru", "password", "111"), headers);

        ResponseEntity<Map> response = restTemplate.exchange("/login", HttpMethod.POST, request, Map.class);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    /**
     * Проверяет ответ 401 при запросе без токена.
     */
    @Test
    void unauthorizedRequestWithoutToken() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/list?limit=10", Map.class);

        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        Assertions.assertEquals("Error Unauthorized", response.getBody().get("message"));
    }

    /**
     * Проверяет полный жизненный цикл файла от загрузки до удаления.
     */
    @Test
    void fullFileLifecycle() {
        String token = loginAndGetToken("user1@ya.ru", "111");

        ResponseEntity<String> uploadResponse = uploadFile(token, "lifecycle.txt", "hello", String.class);
        Assertions.assertEquals(HttpStatus.OK, uploadResponse.getStatusCode());

        List<Map<String, Object>> files = getFileList(token, 10);
        Assertions.assertTrue(files.stream().anyMatch(f -> "lifecycle.txt".equals(f.get("filename"))));

        HttpEntity<Map<String, String>> renameRequest =
                new HttpEntity<>(Map.of("filename", "lifecycle_renamed.txt"), authHeaders(token, MediaType.APPLICATION_JSON));
        ResponseEntity<String> renameResponse =
                restTemplate.exchange("/file?filename=lifecycle.txt", HttpMethod.PUT, renameRequest, String.class);
        Assertions.assertEquals(HttpStatus.OK, renameResponse.getStatusCode());

        files = getFileList(token, 10);
        Assertions.assertTrue(files.stream().anyMatch(f -> "lifecycle_renamed.txt".equals(f.get("filename"))));
        Assertions.assertFalse(files.stream().anyMatch(f -> "lifecycle.txt".equals(f.get("filename"))));

        ResponseEntity<byte[]> downloadResponse =
                restTemplate.exchange("/file?filename=lifecycle_renamed.txt", HttpMethod.GET, authRequest(token), byte[].class);
        Assertions.assertEquals(HttpStatus.OK, downloadResponse.getStatusCode());
        Assertions.assertEquals("hello", new String(downloadResponse.getBody(), StandardCharsets.UTF_8));

        ResponseEntity<String> deleteResponse =
                restTemplate.exchange("/file?filename=lifecycle_renamed.txt", HttpMethod.DELETE, authRequest(token), String.class);
        Assertions.assertEquals(HttpStatus.OK, deleteResponse.getStatusCode());

        files = getFileList(token, 10);
        Assertions.assertFalse(files.stream().anyMatch(f -> "lifecycle_renamed.txt".equals(f.get("filename"))));
    }

    /**
     * Проверяет ответ 400 при повторной загрузке файла с тем же именем.
     */
    @Test
    void uploadDuplicateFileReturnsError() {
        String token = loginAndGetToken("user1@ya.ru", "111");

        ResponseEntity<String> first = uploadFile(token, "duplicate.txt", "data", String.class);
        Assertions.assertEquals(HttpStatus.OK, first.getStatusCode());

        ResponseEntity<Map> second = uploadFile(token, "duplicate.txt", "data2", Map.class);
        Assertions.assertEquals(HttpStatus.BAD_REQUEST, second.getStatusCode());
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
        String token = loginAndGetToken("user1@ya.ru", "111");

        ResponseEntity<String> logoutResponse = restTemplate.exchange("/logout", HttpMethod.POST, authRequest(token), String.class);
        Assertions.assertEquals(HttpStatus.OK, logoutResponse.getStatusCode());

        ResponseEntity<Map> listResponse = restTemplate.exchange("/list?limit=10", HttpMethod.GET, authRequest(token), Map.class);
        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, listResponse.getStatusCode());
    }
}
