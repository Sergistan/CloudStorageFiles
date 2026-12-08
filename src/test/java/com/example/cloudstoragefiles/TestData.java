package com.example.cloudstoragefiles;

import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestAuth;
import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.models.response.ResponseJWT;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Общие тестовые данные для модульных тестов.
 */
public class TestData {

    /**
     * Токен без префикса Bearer.
     */
    public static final String TOKEN_1 = "Token_1";

    /**
     * Второй токен без префикса Bearer.
     */
    public static final String TOKEN_2 = "Token_2";

    /**
     * Токен с префиксом Bearer.
     */
    public static final String BEARER_TOKEN = "Bearer Token";

    /**
     * Часть токена после префикса Bearer.
     */
    public static final String BEARER_TOKEN_SPLIT = BEARER_TOKEN.split(" ")[1];

    /**
     * Часть токена после среза первых 7 символов.
     */
    public static final String BEARER_TOKEN_SUBSTRING_7 = BEARER_TOKEN.substring(7);

    /**
     * Идентификатор первого пользователя.
     */
    public static final Long USER_ID_1 = 1L;

    /**
     * Логин первого пользователя.
     */
    public static final String USERNAME_1 = "Username_1";

    /**
     * Пароль первого пользователя.
     */
    public static final String PASSWORD_1 = "Password_1";

    /**
     * Первый пользователь.
     */
    public static final User USER_1 = new User(USER_ID_1, USERNAME_1, PASSWORD_1);

    /**
     * Идентификатор второго пользователя.
     */
    public static final Long USER_ID_2 = 2L;

    /**
     * Логин второго пользователя.
     */
    public static final String USERNAME_2 = "Username_2";

    /**
     * Пароль второго пользователя.
     */
    public static final String PASSWORD_2 = "Password_2";

    /**
     * Второй пользователь.
     */
    public static final User USER_2 = new User(USER_ID_2, USERNAME_2, PASSWORD_2);

    /**
     * Идентификатор первого файла.
     */
    public static final Long FILE_ID_1 = 1L;

    /**
     * Имя первого файла.
     */
    public static final String FILENAME_1 = "Filename_1";

    /**
     * Размер первого файла.
     */
    public static final Long SIZE_1 = 100L;

    /**
     * Содержимое первого файла.
     */
    public static final byte[] FILE_CONTENT_1 = FILENAME_1.getBytes();

    /**
     * Первый файл, принадлежит первому пользователю.
     */
    public static final File FILE_1 = new File(FILE_ID_1, FILENAME_1, LocalDateTime.now(), SIZE_1, FILE_CONTENT_1, USER_1);

    /**
     * Идентификатор второго файла.
     */
    public static final Long FILE_ID_2 = 2L;

    /**
     * Имя второго файла.
     */
    public static final String FILENAME_2 = "Filename_2";

    /**
     * Размер второго файла.
     */
    public static final Long SIZE_2 = 200L;

    /**
     * Содержимое второго файла.
     */
    public static final byte[] FILE_CONTENT_2 = FILENAME_2.getBytes();

    /**
     * Второй файл, принадлежит второму пользователю.
     */
    public static final File FILE_2 = new File(FILE_ID_2, FILENAME_2, LocalDateTime.now(), SIZE_2, FILE_CONTENT_2, USER_2);

    /**
     * Идентификатор третьего файла.
     */
    public static final Long FILE_ID_3 = 4L;

    /**
     * Имя третьего файла.
     */
    public static final String FILENAME_3 = "Filename_3";

    /**
     * Размер третьего файла.
     */
    public static final Long SIZE_4 = 400L;

    /**
     * Заглушка отсутствующего содержимого файла.
     */
    public static final byte[] NULL_FILE_CONTENT = null;

    /**
     * Файл с отсутствующим содержимым.
     */
    public static final File FILE_WITH_NULL_FILE_CONTENT = new File(FILE_ID_3, FILENAME_3, LocalDateTime.now(), SIZE_4, NULL_FILE_CONTENT, USER_1);

    /**
     * Заглушка отсутствующего файла.
     */
    public static final File FILE_NULL = null;

    /**
     * Пустое имя файла.
     */
    public static final String FILENAME_EMPTY = null;

    /**
     * Новое имя файла при переименовании.
     */
    public static final String NEW_FILENAME = "New_Filename";

    /**
     * Запрос на переименование с новым именем.
     */
    public static final RequestEditFileName REQUEST_EDIT_FILE_NAME = new RequestEditFileName(NEW_FILENAME);

    /**
     * Запрос на переименование с повторяющимся именем.
     */
    public static final RequestEditFileName REQUEST_EDIT_FILE_NAME_REPEAT = new RequestEditFileName(FILENAME_1);

    /**
     * Загружаемый файл для тестов.
     */
    public static final MultipartFile MULTIPART_FILE = new MockMultipartFile(FILENAME_2, FILE_CONTENT_2);

    /**
     * Элемент списка первого файла.
     */
    public static final ResponseFile RESPONSE_FILE_1 = new ResponseFile(FILENAME_1, SIZE_1);

    /**
     * Элемент списка второго файла.
     */
    public static final ResponseFile RESPONSE_FILE_2 = new ResponseFile(FILENAME_2, SIZE_2);

    /**
     * Ожидаемый список файлов.
     */
    public static final List<ResponseFile> RESPONSE_FILE_LIST = List.of(RESPONSE_FILE_1, RESPONSE_FILE_2);

    /**
     * Корректный лимит списка файлов.
     */
    public static final Integer LIMIT = 100;

    /**
     * Лимит со значением null.
     */
    public static final Integer LIMIT_NULL = null;

    /**
     * Отрицательный лимит списка файлов.
     */
    public static final Integer LIMIT_NEGATIVE = -1;

    /**
     * Запрос на вход первого пользователя.
     */
    public static final RequestAuth REQUEST_AUTH = new RequestAuth(USERNAME_1, PASSWORD_1);

    /**
     * Ожидаемый ответ с токеном.
     */
    public static final ResponseJWT RESPONSE_JWT = new ResponseJWT(TOKEN_1);

    /**
     * Токен аутентификации с учетными данными первого пользователя.
     */
    public static final UsernamePasswordAuthenticationToken USERNAME_PASSWORD_AUTH_TOKEN = new UsernamePasswordAuthenticationToken(USERNAME_1, PASSWORD_1);
}
