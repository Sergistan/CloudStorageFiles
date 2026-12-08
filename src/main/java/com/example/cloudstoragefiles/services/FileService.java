package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.models.File;
import com.example.cloudstoragefiles.models.User;
import com.example.cloudstoragefiles.models.request.RequestEditFileName;
import com.example.cloudstoragefiles.models.response.ResponseFile;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.FileRepository;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    public FileService(AuthRepository authRepository, FileRepository fileRepository) {
        this.authRepository = authRepository;
        this.fileRepository = fileRepository;
    }

    public boolean uploadFile(String authToken, String filename, MultipartFile multipartFile) {
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized();
        }
        if (StringUtils.isBlank(filename) || multipartFile == null || multipartFile.isEmpty()) {
            throw new ErrorInputData();
        }
        if (fileRepository.findByUserAndFilename(user, filename) != null) {
            throw new ErrorInputData();
        }
        try {
            File uploadFile = new File(filename, LocalDateTime.now(), multipartFile.getSize(), multipartFile.getBytes(), user);
            fileRepository.save(uploadFile);
        } catch (IOException e) {
            throw new ErrorInputData();
        }
        return true;
    }

    public void deleteFile(String authToken, String filename) {
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized();
        }
        if (StringUtils.isBlank(filename)) {
            throw new ErrorInputData();
        }
        long deletedCount = fileRepository.deleteByUserAndFilename(user, filename);
        if (deletedCount == 0) {
            throw new ErrorDeleteFile();
        }
    }

    public byte[] downloadFile(String authToken, String filename) {
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized();
        }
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
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized();
        }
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
        if (fileRepository.findByUserAndFilename(user, newFilename) != null) {
            throw new ErrorInputData();
        }
        int updatedCount = fileRepository.setNewFilenameByUserAndFilename(newFilename, user, filename);
        if (updatedCount == 0) {
            throw new ErrorInputData();
        }
    }

    public List<ResponseFile> getAllFiles(String authToken, Integer limit) {
        User user = getUserByToken(authToken);
        if (user == null) {
            throw new ErrorUnauthorized();
        }
        if (limit == null || limit <= 0) {
            throw new ErrorInputData();
        }
        try {
            return fileRepository.findAllByUser(user, PageRequest.of(0, limit)).getContent();
        } catch (DataAccessException e) {
            throw new ErrorGettingFileList();
        }
    }

    public User getUserByToken(String authToken) {
        if (authToken != null && authToken.startsWith("Bearer ")) {
            String tokenWithoutBearer = authToken.substring(7);
            return authRepository.getAuthenticationUserByToken(tokenWithoutBearer);
        }
        return null;
    }
}
