package com.example.cloudstoragefiles.services;

import com.example.cloudstoragefiles.exceptions.*;
import com.example.cloudstoragefiles.repositories.AuthRepository;
import com.example.cloudstoragefiles.repositories.FileRepository;
import com.example.cloudstoragefiles.repositories.UserRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static com.example.cloudstoragefiles.TestData.*;
import static org.junit.jupiter.api.Assertions.assertThrows;


@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class FileServiceTest {
    @InjectMocks
    private FileService fileService;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private AuthRepository authRepository;

    @Mock
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        Mockito.when(authRepository.getAuthenticationUserByToken(BEARER_TOKEN_SPLIT)).thenReturn(USER_1);
        Mockito.when(userRepository.findUserByLogin(USERNAME_1)).thenReturn(USER_1);
    }

    @Test
    void uploadFile() {
        Assertions.assertTrue(fileService.uploadFile(BEARER_TOKEN, FILENAME_1, MULTIPART_FILE));
    }

    @Test
    void uploadFileUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.uploadFile(TOKEN_1, FILENAME_1, MULTIPART_FILE));
    }

    @Test
    void uploadFileDuplicateException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        assertThrows(ErrorInputData.class, () -> fileService.uploadFile(BEARER_TOKEN, FILENAME_1, MULTIPART_FILE));
    }

    @Test
    void deleteFile() {
        Mockito.when(fileRepository.deleteByUserAndFilename(USER_1, FILENAME_1)).thenReturn(1);
        fileService.deleteFile(BEARER_TOKEN, FILENAME_1);
        Mockito.verify(fileRepository, Mockito.times(1)).deleteByUserAndFilename(USER_1, FILENAME_1);
    }

    @Test
    void deleteFileUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.deleteFile(TOKEN_1, FILENAME_1));
    }

    @Test
    void deleteFileInputDataException() {
        assertThrows(ErrorInputData.class, () -> fileService.deleteFile(BEARER_TOKEN, FILENAME_EMPTY));
    }

    @Test
    void errorDeleteFileException() {
        Mockito.when(fileRepository.deleteByUserAndFilename(USER_1, FILENAME_1)).thenReturn(0);
        assertThrows(ErrorDeleteFile.class, () -> fileService.deleteFile(BEARER_TOKEN, FILENAME_1));
    }

    @Test
    void downloadFile() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        Assertions.assertEquals(FILE_CONTENT_1, fileService.downloadFile(BEARER_TOKEN, FILENAME_1));
    }

    @Test
    void downloadFileUnauthorizedException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        assertThrows(ErrorUnauthorized.class, () -> fileService.downloadFile(TOKEN_1, FILENAME_1));
    }

    @Test
    void downloadFileInputDataException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        assertThrows(ErrorInputData.class, () -> fileService.downloadFile(BEARER_TOKEN, FILENAME_2));
    }

    @Test
    void downloadFileErrorUploadException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_3)).thenReturn(FILE_WITH_NULL_FILE_CONTENT);
        assertThrows(ErrorUploadFile.class, () -> fileService.downloadFile(BEARER_TOKEN, FILENAME_3));
    }

    @Test
    void editFileName() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        Mockito.when(fileRepository.setNewFilenameByUserAndFilename(NEW_FILENAME, USER_1, FILENAME_1)).thenReturn(1);
        fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME);
        Mockito.verify(fileRepository, Mockito.times(1)).setNewFilenameByUserAndFilename(NEW_FILENAME, USER_1, FILENAME_1);
    }

    @Test
    void editFileNameUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.editFileName(TOKEN_1, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    @Test
    void editFileNameInputDataException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_NULL);
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    @Test
    void editFileNameSameNameException() {
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME_REPEAT));
    }

    @Test
    void editFileNameNewNameOccupiedException() {
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, FILENAME_1)).thenReturn(FILE_1);
        Mockito.when(fileRepository.findByUserAndFilename(USER_1, NEW_FILENAME)).thenReturn(FILE_2);
        assertThrows(ErrorInputData.class, () -> fileService.editFileName(BEARER_TOKEN, FILENAME_1, REQUEST_EDIT_FILE_NAME));
    }

    @Test
    void getAllFiles() {
        Mockito.when(fileRepository.findAllByUser(USER_1, PageRequest.of(0, LIMIT))).thenReturn(new PageImpl<>(RESPONSE_FILE_LIST));
        Assertions.assertEquals(RESPONSE_FILE_LIST, fileService.getAllFiles(BEARER_TOKEN, LIMIT));
    }

    @Test
    void getAllFilesUnauthorizedException() {
        assertThrows(ErrorUnauthorized.class, () -> fileService.getAllFiles(TOKEN_1, LIMIT));
    }

    @Test
    void getAllFilesInputDataException() {
        assertThrows(ErrorInputData.class, () -> fileService.getAllFiles(BEARER_TOKEN, LIMIT_NULL));
    }

    @Test
    void getAllFilesNegativeLimitException() {
        assertThrows(ErrorInputData.class, () -> fileService.getAllFiles(BEARER_TOKEN, LIMIT_NEGATIVE));
    }

    @Test
    void getAllFilesErrorGettingFileListException() {
        Mockito.when(fileRepository.findAllByUser(USER_1, PageRequest.of(0, LIMIT)))
                .thenThrow(new DataAccessResourceFailureException("db is down"));
        assertThrows(ErrorGettingFileList.class, () -> fileService.getAllFiles(BEARER_TOKEN, LIMIT));
    }
}
