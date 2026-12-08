package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.FileRepository;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class FileService {

    private final AuthRepository authRepository;
    private final FileRepository fileRepository;

    public FileService(AuthRepository authRepository, FileRepository fileRepository) {
        this.authRepository = authRepository;
        this.fileRepository = fileRepository;
    }

    public void uploadFile(String authToken, String filename, MultipartFile multipartFile) {
        User user = getAuthorizedUser(authToken);
        if (StringUtils.isBlank(filename) || multipartFile == null || multipartFile.isEmpty()) {
            throw new ErrorInputData();
        }
        // повторная загрузка файла с тем же именем запрещена
        if (fileRepository.findByUserAndFilename(user, filename) != null) {
            throw new ErrorInputData();
        }
        try {
            File uploadFile = new File(filename, LocalDateTime.now(), multipartFile.getSize(), multipartFile.getBytes(), user);
            fileRepository.save(uploadFile);
        } catch (IOException e) {
            throw new ErrorInputData();
        }
    }

    public void deleteFile(String authToken, String filename) {
        User user = getAuthorizedUser(authToken);
        if (StringUtils.isBlank(filename)) {
            throw new ErrorInputData();
        }
        long deletedCount = fileRepository.deleteByUserAndFilename(user, filename);
        if (deletedCount == 0) {
            throw new ErrorDeleteFile();
        }
    }

    public byte[] downloadFile(String authToken, String filename) {
        User user = getAuthorizedUser(authToken);
        File file = fileRepository.findByUserAndFilename(user, filename);
        if (file == null) {
            throw new ErrorInputData();
        }
        byte[] fileContent = file.getFileContent();
        if (fileContent == null) {
            throw new ErrorUploadFile();
        }
        return fileContent;
    }

    public void editFileName(String authToken, String filename, RequestEditFileName requestEditFileName) {
        User user = getAuthorizedUser(authToken);
        String newFilename = requestEditFileName == null ? null : requestEditFileName.getFilename();
        if (StringUtils.isAnyBlank(filename, newFilename)) {
            throw new ErrorInputData();
        }
        if (filename.equals(newFilename)) {
            throw new ErrorInputData();
        }
        if (fileRepository.findByUserAndFilename(user, filename) == null) {
            throw new ErrorInputData();
        }
        // новое имя уже занято у этого пользователя
        if (fileRepository.findByUserAndFilename(user, newFilename) != null) {
            throw new ErrorInputData();
        }
        int updatedCount = fileRepository.setNewFilenameByUserAndFilename(newFilename, user, filename);
        if (updatedCount == 0) {
            throw new ErrorInputData();
        }
    }

    public List<ResponseFile> getAllFiles(String authToken, Integer limit) {
        User user = getAuthorizedUser(authToken);
        if (limit == null || limit <= 0) {
            throw new ErrorInputData();
        }
        try {
            // проекция filename+size: содержимое файлов из БД не загружается
            return fileRepository.findAllByUser(user, PageRequest.of(0, limit)).getContent();
        } catch (DataAccessException e) {
            throw new ErrorGettingFileList();
        }
    }

    // единая проверка токена для всех операций с файлами
    private User getAuthorizedUser(String authToken) {
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized();
        }
        return user;
    }

    private User getUserByToken(String authToken) {
        if (authToken != null && authToken.startsWith("Bearer ")) {
            String tokenWithoutBearer = authToken.substring(7);
            return authRepository.getAuthenticationUserByToken(tokenWithoutBearer);
        }
        return null;
    }
}
