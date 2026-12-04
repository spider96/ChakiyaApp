package com.school.schoolMngCore.service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;


public interface StorageService {
    String uploadImage(MultipartFile file) throws IOException;

    public Map<String, String> generateSignedParams(String fileName);

    public boolean isValid(String file, long exp, String sig);

    void deleteImage(String fileName) throws IOException;
}
