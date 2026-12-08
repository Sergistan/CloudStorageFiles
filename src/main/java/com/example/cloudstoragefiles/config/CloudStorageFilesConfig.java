package com.example.cloudstoragefiles.config;

import com.example.cloudstoragefiles.exceptions.ErrorIdGenerator;
import com.example.cloudstoragefiles.jwt.JWTFilter;
import com.example.cloudstoragefiles.models.response.ResponseError;
import com.example.cloudstoragefiles.services.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

/**
 * Конфигурация Spring Security для REST-сервисов облачного хранилища.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class CloudStorageFilesConfig {

    private final UserService userService;
    private final JWTFilter jwtFilter;
    private final ObjectMapper objectMapper;
    private final ErrorIdGenerator errorIdGenerator;

    @Value("${cors.credentials}")
    private Boolean credentials;

    @Value("${cors.origins}")
    private String origins;

    @Value("${cors.methods}")
    private String methods;

    @Value("${cors.headers}")
    private String headers;

    public CloudStorageFilesConfig(UserService userService, JWTFilter jwtFilter, ObjectMapper objectMapper, ErrorIdGenerator errorIdGenerator) {
        this.userService = userService;
        this.jwtFilter = jwtFilter;
        this.objectMapper = objectMapper;
        this.errorIdGenerator = errorIdGenerator;
    }

    /**
     * Настраивает цепочку фильтров безопасности.
     * Приложение работает без сессий и CSRF, каждый запрос авторизуется JWT-токеном.
     * Встроенный LogoutFilter отключается, так как он перехватывает POST /logout
     * и возвращает 302 редирект, не доходя до нашего контроллера.
     *
     * @param http строитель конфигурации HttpSecurity.
     * @return готовая цепочка фильтров безопасности.
     * @throws Exception при ошибке конфигурации.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(this::writeUnauthorizedError))
                .authorizeHttpRequests(auth ->
                        auth.requestMatchers("/login").permitAll()
                                .anyRequest().authenticated()
                );

        http.authenticationProvider(authenticationProvider());

        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Формирует JSON-ответ с ошибкой 401 в формате спецификации.
     *
     * @param request http-запрос.
     * @param response http-ответ.
     * @param authException исключение аутентификации.
     * @throws IOException при ошибке записи ответа.
     */
    private void writeUnauthorizedError(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), new ResponseError("Error Unauthorized", errorIdGenerator.nextId()));
    }

    /**
     * Создает провайдер аутентификации, который сверяет логин и пароль с данными из БД.
     *
     * @return провайдер DaoAuthenticationProvider с BCrypt-кодировщиком паролей.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(passwordEncoder());

        authProvider.setUserDetailsService(userService);

        return authProvider;
    }

    /**
     * Создает менеджер аутентификации для проверки учетных данных при входе.
     *
     * @param authConfig конфигурация аутентификации.
     * @return менеджер аутентификации.
     * @throws Exception при ошибке получения менеджера.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    /**
     * Создает кодировщик паролей на алгоритме BCrypt.
     *
     * @return кодировщик паролей.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Настраивает CORS для запросов из веб-интерфейса.
     *
     * @return источник конфигурации CORS.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        final CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowCredentials(credentials);
        configuration.setAllowedOrigins(List.of(origins));
        configuration.setAllowedMethods(List.of(methods));
        configuration.setAllowedHeaders(List.of(headers));
        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
