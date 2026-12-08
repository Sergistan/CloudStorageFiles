package com.example.cloudstoragefiles.repositories;

import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface FileRepository extends JpaRepository<File, Long> {

    @Modifying
    @Query("DELETE FROM File f WHERE f.user = ?1 AND f.filename = ?2")
    int deleteByUserAndFilename(User user, String filename);

    File findByUserAndFilename(User user, String filename);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE File f SET f.filename = ?1 WHERE f.user = ?2 AND f.filename = ?3")
    int setNewFilenameByUserAndFilename(String newFilename, User user, String filename);

    @Query("SELECT new com.example.cloudstoragefiles.models.response.ResponseFile(f.filename, f.size) FROM File f WHERE f.user = ?1")
    Page<ResponseFile> findAllByUser(User user, Pageable pageable);
}
