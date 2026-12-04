package com.school.schoolMngCore.serviceImp;

import com.school.schoolMngCore.repository.StudentRepository;
import com.school.schoolMngCore.service.StorageService;
import com.school.schoolMngCore.util.Util;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.io.File;
import java.nio.file.Files;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final Util util;

    @Value("${image.upload.dir}")
    private String uploadDir;

    @Value("${app.base-url}")
    private String baseUrl;

    @Override
    public String uploadImage(MultipartFile file) throws IOException {

           return util.uploadImage(file);

    }

    @Override
    public Map<String, String> generateSignedParams(String fileName) {
        return util.generateSignedParams(fileName);
    }

    @Override
    public boolean isValid(String file, long exp, String sig) {
        return util.isValid(file, exp, sig);
    }

    @Override
    public void deleteImage(String fileName) throws IOException {
        util.deleteImage(fileName);
    }
}
