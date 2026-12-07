package com.restful.api.service.impl;

import com.restful.api.service.StorageService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dịch vụ lưu trữ tệp tải lên (MultipartFile) phục vụ upload icon Category và ảnh Product.
 */
@Service
public class FileSystemStorageServiceImpl implements StorageService {

    private final Path uploadRoot = Paths.get(System.getProperty("java.io.tmpdir"), "springmvc-api-uploads");

    @Override
    public String store(MultipartFile file, String prefix) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            Files.createDirectories(uploadRoot);
            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null) {
                int dotIdx = original.lastIndexOf('.');
                if (dotIdx >= 0) {
                    ext = original.substring(dotIdx).replaceAll("[^a-zA-Z0-9.]", "");
                }
            }
            String safePrefix = (prefix == null || prefix.isBlank()) ? "upload" : prefix;
            String storedName = safePrefix + "-" + UUID.randomUUID() + ext;
            Path destination = uploadRoot.resolve(storedName).normalize();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedName;
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể lưu tệp tải lên: " + ex.getMessage(), ex);
        }
    }
}
