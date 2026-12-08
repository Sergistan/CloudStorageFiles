package com.example.cloudstoragefiles;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CloudStorageFilesApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private TestRestTemplate restTemplate;

    private String loginAndGetToken(String login, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", login, "password", password), headers);

        ResponseEntity<Map> response = restTemplate.exchange("/login", HttpMethod.POST, request, Map.class);

        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody().get("auth-token").toString();
    }

    private HttpHeaders authHeaders(String token, MediaType contentType) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + token);
        if (contentType != null) {
            headers.setContentType(contentType);
        }
        return headers;
    }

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

    private List<Map<String, Object>> getFileList(String token, int limit) {
        HttpEntity<Void> request = new HttpEntity<>(authHeaders(token, null));
        ResponseEntity<List> response = restTemplate.exchange("/list?limit=" + limit, HttpMethod.GET, request, List.class);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    @Test
    void loginWithValidCredentials() {
        String token = loginAndGetToken("user1@ya.ru", "111");
        Assertions.assertFalse(token.isEmpty());
    }

    @Test
    void loginWithInvalidCredentials() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", "user1@ya.ru", "password", "wrong"), headers);

        ResponseEntity<Map> response = restTemplate.exchange("/login", HttpMethod.POST, request, Map.class);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Assertions.assertEquals("Error Bad Credentials", response.getBody().get("message"));
    }

    @Test
    void loginWithUnknownUser() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("login", "nobody@ya.ru", "password", "111"), headers);

        ResponseEntity<Map> response = restTemplate.exchange("/login", HttpMethod.POST, request, Map.class);

        Assertions.assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void unauthorizedRequestWithoutToken() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/list?limit=10", Map.class);

        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        Assertions.assertEquals("Error Unauthorized", response.getBody().get("message"));
    }

    @Test
    void fullFileLifecycle() {
        String token = loginAndGetToken("user1@ya.ru", "111");

        // загрузка
        ResponseEntity<String> uploadResponse = uploadFile(token, "lifecycle.txt", "hello", String.class);
        Assertions.assertEquals(HttpStatus.OK, uploadResponse.getStatusCode());

        // файл появился в списке
        List<Map<String, Object>> files = getFileList(token, 10);
        Assertions.assertTrue(files.stream().anyMatch(f -> "lifecycle.txt".equals(f.get("filename"))));

        // переименование
        HttpEntity<Map<String, String>> renameRequest =
                new HttpEntity<>(Map.of("filename", "lifecycle_renamed.txt"), authHeaders(token, MediaType.APPLICATION_JSON));
        ResponseEntity<String> renameResponse =
                restTemplate.exchange("/file?filename=lifecycle.txt", HttpMethod.PUT, renameRequest, String.class);
        Assertions.assertEquals(HttpStatus.OK, renameResponse.getStatusCode());

        // в списке новое имя, старого нет
        files = getFileList(token, 10);
        Assertions.assertTrue(files.stream().anyMatch(f -> "lifecycle_renamed.txt".equals(f.get("filename"))));
        Assertions.assertFalse(files.stream().anyMatch(f -> "lifecycle.txt".equals(f.get("filename"))));

        // скачивание содержимого
        HttpEntity<Void> downloadRequest = new HttpEntity<>(authHeaders(token, null));
        ResponseEntity<byte[]> downloadResponse =
                restTemplate.exchange("/file?filename=lifecycle_renamed.txt", HttpMethod.GET, downloadRequest, byte[].class);
        Assertions.assertEquals(HttpStatus.OK, downloadResponse.getStatusCode());
        Assertions.assertEquals("hello", new String(downloadResponse.getBody(), StandardCharsets.UTF_8));

        // удаление
        ResponseEntity<String> deleteResponse =
                restTemplate.exchange("/file?filename=lifecycle_renamed.txt", HttpMethod.DELETE, downloadRequest, String.class);
        Assertions.assertEquals(HttpStatus.OK, deleteResponse.getStatusCode());

        files = getFileList(token, 10);
        Assertions.assertFalse(files.stream().anyMatch(f -> "lifecycle_renamed.txt".equals(f.get("filename"))));
    }

    @Test
    void uploadDuplicateFileReturnsError() {
        String token = loginAndGetToken("user1@ya.ru", "111");

        ResponseEntity<String> first = uploadFile(token, "duplicate.txt", "data", String.class);
        Assertions.assertEquals(HttpStatus.OK, first.getStatusCode());

        ResponseEntity<Map> second = uploadFile(token, "duplicate.txt", "data2", Map.class);
        Assertions.assertEquals(HttpStatus.BAD_REQUEST, second.getStatusCode());
        Assertions.assertEquals("Error Input Data", second.getBody().get("message"));

        // очистка за собой
        HttpEntity<Void> deleteRequest = new HttpEntity<>(authHeaders(token, null));
        restTemplate.exchange("/file?filename=duplicate.txt", HttpMethod.DELETE, deleteRequest, String.class);
    }

    @Test
    void logoutInvalidatesToken() {
        String token = loginAndGetToken("user1@ya.ru", "111");

        HttpEntity<Void> logoutRequest = new HttpEntity<>(authHeaders(token, null));
        ResponseEntity<String> logoutResponse = restTemplate.exchange("/logout", HttpMethod.POST, logoutRequest, String.class);
        Assertions.assertEquals(HttpStatus.OK, logoutResponse.getStatusCode());

        // токен больше не действует
        ResponseEntity<Map> listResponse = restTemplate.exchange("/list?limit=10", HttpMethod.GET, logoutRequest, Map.class);
        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, listResponse.getStatusCode());
    }
}
