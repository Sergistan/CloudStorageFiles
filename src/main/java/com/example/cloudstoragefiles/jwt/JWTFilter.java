package com.example.cloudstoragefiles.jwt;

import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.services.UserService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Фильтр проверки JWT-токена для каждого входящего запроса.
 * Токен берется из заголовка auth-token, проверяется подпись, срок действия
 * и наличие в хранилище активных токенов.
 */
@Component
@Slf4j
public class JWTFilter extends OncePerRequestFilter {

    private final JWTUtils jwtUtils;
    private final UserService userService;
    private final AuthRepository authRepository;

    public JWTFilter(JWTUtils jwtUtils, UserService userService, AuthRepository authRepository) {
        this.jwtUtils = jwtUtils;
        this.userService = userService;
        this.authRepository = authRepository;
    }

    /**
     * Проверяет JWT-токен из заголовка auth-token.
     * При валидном и зарегистрированном токене помещает пользователя
     * в SecurityContext, иначе запрос остается неавторизованным.
     *
     * @param request входящий http-запрос.
     * @param response http-ответ.
     * @param filterChain цепочка фильтров.
     * @throws ServletException при ошибке сервлета.
     * @throws IOException при ошибке ввода-вывода.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        final String requestTokenHeader = request.getHeader("auth-token");
        String username = null;
        String jwtToken = null;
        if (requestTokenHeader != null && requestTokenHeader.startsWith("Bearer ")) {
            jwtToken = requestTokenHeader.substring(7);
            try {
                username = jwtUtils.getUsernameFromToken(jwtToken);
            } catch (ExpiredJwtException e) {
                log.error("Срок действия JWT-токена истек");
                authRepository.deleteAuthenticationUserByToken(jwtToken);
            } catch (IllegalArgumentException | JwtException e) {
                log.error("Не удалось разобрать JWT-токен");
            }
        } else {
            log.warn("JWT-токен не начинается с префикса Bearer");
        }

        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            User storedUser = authRepository.getAuthenticationUserByToken(jwtToken);
            if (storedUser == null) {
                log.warn("Токен не зарегистрирован (истек или выполнен выход)");
                filterChain.doFilter(request, response);
                return;
            }
            try {
                UserDetails userDetails = userService.loadUserByUsername(username);
                if (jwtUtils.isValidateToken(jwtToken, userDetails)) {
                    UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    usernamePasswordAuthenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
                }
            } catch (UsernameNotFoundException e) {
                log.error("Пользователь из токена не найден: {}", username);
            }
        }
        filterChain.doFilter(request, response);
    }
}
