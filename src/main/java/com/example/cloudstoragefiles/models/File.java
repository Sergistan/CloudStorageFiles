package com.example.cloudstoragefiles.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Запись о файле пользователя: метаданные хранятся в базе данных,
 * а содержимое — на диске под глобально уникальным ключом storageKey.
 * Имя файла уникально в пределах одного владельца.
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "files", uniqueConstraints = {
        @UniqueConstraint(name = "files_user_filename_key", columnNames = {"user_id", "filename"}),
        @UniqueConstraint(name = "files_storage_key_key", columnNames = {"storage_key"})
})
public class File {

    /**
     * Уникальный идентификатор записи о файле.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Имя файла, уникальное для владельца.
     */
    @Column(name = "filename", nullable = false)
    @NotNull
    private String filename;

    /**
     * Дата последнего изменения файла.
     */
    @Column(name = "edited_at")
    private LocalDateTime editedAt;

    /**
     * Размер файла в байтах.
     */
    @Column(name = "size")
    @NotNull
    private Long size;

    /**
     * Ключ файла в дисковом хранилище, глобально уникальный.
     */
    @Column(name = "storage_key", nullable = false)
    @NotNull
    private String storageKey;

    /**
     * Владелец файла.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    /**
     * Создает запись о файле с заданными параметрами.
     *
     * @param filename имя файла.
     * @param editedAt дата изменения.
     * @param size размер в байтах.
     * @param storageKey ключ файла в дисковом хранилище.
     * @param user владелец файла.
     */
    public File(String filename, LocalDateTime editedAt, long size, String storageKey, User user) {
        this.filename = filename;
        this.editedAt = editedAt;
        this.size = size;
        this.storageKey = storageKey;
        this.user = user;
    }
}
