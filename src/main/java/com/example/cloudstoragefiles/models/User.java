package com.example.cloudstoragefiles.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Пользователь облачного хранилища.
 * Реализует UserDetails, поэтому используется Spring Security при аутентификации.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
public class User implements UserDetails {

    /**
     * Уникальный идентификатор пользователя.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Логин пользователя, используется как имя при входе.
     */
    @Column(name = "login", unique = true)
    @NotNull
    private String login;

    /**
     * Хэш пароля пользователя в формате BCrypt.
     */
    @Column(name = "password")
    @NotNull
    private String password;

    /**
     * Возвращает список прав доступа пользователя.
     *
     * @return пустой список, так как роли не используются.
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    /**
     * Возвращает логин пользователя в качестве имени.
     *
     * @return логин пользователя.
     */
    @Override
    public String getUsername() {
        return login;
    }

    /**
     * Указывает, не истек ли срок учетной записи.
     *
     * @return true, учетная запись всегда активна.
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * Указывает, не заблокирована ли учетная запись.
     *
     * @return true, учетная запись никогда не блокируется.
     */
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /**
     * Указывает, не истек ли срок действия пароля.
     *
     * @return true, срок пароля не проверяется.
     */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Указывает, включена ли учетная запись.
     *
     * @return true, учетная запись всегда включена.
     */
    @Override
    public boolean isEnabled() {
        return true;
    }
}
