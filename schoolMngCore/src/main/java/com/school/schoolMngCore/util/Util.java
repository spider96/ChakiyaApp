package com.school.schoolMngCore.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;


import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class Util {

    @Value("${image.upload.dir}")
    private String uploadDir;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${image.signing.secret}")
    private String secret;

    @Value("${image.url.expiry.seconds}")
    private long expirySeconds;


    public String uploadImage(MultipartFile file) throws IOException {

        // Validate file type
        String contentType = file.getContentType();
        if (!("image/jpeg".equals(contentType) || "image/png".equals(contentType))) {
            throw new IllegalArgumentException("Only JPG and PNG files are allowed");
        }

        // Create directory if not exists
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // Generate unique filename
        String extension = contentType.equals("image/png") ? ".png" : ".jpg";
        String fileName = UUID.randomUUID() + extension;

        File destination = new File(dir, fileName);
        Files.copy(file.getInputStream(), destination.toPath());

        return fileName;
    }


    public Map<String, String> generateSignedParams(String fileName) {

        long expiresAt = System.currentTimeMillis() / 1000 + expirySeconds;
        String data = fileName + ":" + expiresAt;

        String signature = hmacSha256(data, secret);

        Map<String, String> params = new HashMap<>();
        params.put("file", fileName);
        params.put("exp", String.valueOf(expiresAt));
        params.put("sig", signature);

        return params;
    }

    public boolean isValid(String file, long exp, String sig) {

        if (System.currentTimeMillis() / 1000 > exp) {
            return false;
        }

        String expected = hmacSha256(file + ":" + exp, secret);
        return expected.equals(sig);
    }

    public void deleteImage(String fileName) throws IOException {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        String sanitized = fileName.trim();
        if (sanitized.contains("..") || sanitized.contains("/") || sanitized.contains("\\")) {
            throw new IllegalArgumentException("Invalid file name");
        }
        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(sanitized).normalize();
        if (!target.startsWith(baseDir)) {
            throw new IllegalArgumentException("Invalid file path");
        }
        Files.deleteIfExists(target);
    }

    private String hmacSha256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes()));
        } catch (Exception e) {
            throw new RuntimeException("Signing failed");
        }
    }
}
