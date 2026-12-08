package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Репозиторий пользователей.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Ищет пользователя по логину.
     *
     * @param login логин пользователя.
     * @return найденный пользователь или null.
     */
    User findUserByLogin(String login);

}
