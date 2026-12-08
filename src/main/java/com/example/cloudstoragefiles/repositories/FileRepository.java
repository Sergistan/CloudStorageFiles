package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * Репозиторий файлов пользователей.
 */
public interface FileRepository extends JpaRepository<File, Long> {

    /**
     * Удаляет файл пользователя по имени.
     *
     * @param user владелец файла.
     * @param filename имя файла.
     * @return количество удаленных записей.
     */
    @Modifying
    @Query("DELETE FROM File f WHERE f.user = ?1 AND f.filename = ?2")
    int deleteByUserAndFilename(User user, String filename);

    /**
     * Ищет файл пользователя по имени.
     *
     * @param user владелец файла.
     * @param filename имя файла.
     * @return найденный файл или null.
     */
    File findByUserAndFilename(User user, String filename);

    /**
     * Переименовывает файл пользователя.
     *
     * @param newFilename новое имя файла.
     * @param user владелец файла.
     * @param filename текущее имя файла.
     * @return количество обновленных записей.
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE File f SET f.filename = ?1 WHERE f.user = ?2 AND f.filename = ?3")
    int setNewFilenameByUserAndFilename(String newFilename, User user, String filename);

    /**
     * Возвращает страницу файлов пользователя только с именем и размером.
     * Содержимое файлов из базы данных не загружается.
     *
     * @param user владелец файлов.
     * @param pageable параметры постраничной выборки.
     * @return страница с именами и размерами файлов.
     */
    @Query("SELECT new com.example.cloudstoragefiles.models.response.ResponseFile(f.filename, f.size) FROM File f WHERE f.user = ?1")
    Page<ResponseFile> findAllByUser(User user, Pageable pageable);
}
