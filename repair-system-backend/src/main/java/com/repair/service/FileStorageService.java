package com.repair.service;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.UUID;

/**
 * 文件存储服务。
 * storage.type=local（默认）：保存到后端 uploads 目录，通过 /uploads/** 访问；
 * storage.type=minio：优先上传 MinIO，失败时自动降级为本地存储。
 */
@Slf4j
@Service
public class FileStorageService {

    @Value("${storage.type:local}")
    private String storageType;

    @Value("${storage.local-path:uploads}")
    private String localPath;

    @Value("${storage.public-prefix:/uploads}")
    private String publicPrefix;

    @Value("${minio.endpoint:}")
    private String minioEndpoint;

    @Value("${minio.access-key:}")
    private String minioAccessKey;

    @Value("${minio.secret-key:}")
    private String minioSecretKey;

    @Value("${minio.bucket:repair-uploads}")
    private String minioBucket;

    /**
     * 保存文件并返回可访问 URL
     */
    public String store(MultipartFile file) throws Exception {
        String ext = extension(file.getOriginalFilename());
        String datePart = LocalDate.now().toString().replace("-", "/");
        String objectName = datePart + "/" + UUID.randomUUID().toString().replace("-", "") + ext;

        if ("minio".equalsIgnoreCase(storageType)) {
            try {
                return storeToMinio(file, objectName);
            } catch (Exception e) {
                log.warn("MinIO 上传失败，已降级保存到本地: {}", e.getMessage());
            }
        }
        return storeToLocal(file, objectName);
    }

    public Path localBaseDir() {
        return Paths.get(localPath).toAbsolutePath().normalize();
    }

    private String storeToMinio(MultipartFile file, String objectName) throws Exception {
        MinioClient client = MinioClient.builder()
                .endpoint(minioEndpoint)
                .credentials(minioAccessKey, minioSecretKey)
                .build();

        boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(minioBucket).build());
        if (!exists) {
            client.makeBucket(MakeBucketArgs.builder().bucket(minioBucket).build());
        }

        try (InputStream in = file.getInputStream()) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(minioBucket)
                    .object(objectName)
                    .stream(in, file.getSize(), -1)
                    .contentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType())
                    .build());
        }
        return minioEndpoint + "/" + minioBucket + "/" + objectName;
    }

    private String storeToLocal(MultipartFile file, String objectName) throws Exception {
        Path base = localBaseDir();
        Path target = base.resolve(objectName).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法文件路径");
        }
        Files.createDirectories(target.getParent());
        file.transferTo(target.toFile());
        return publicPrefix + "/" + objectName;
    }

    private String extension(String originalName) {
        if (originalName == null || !originalName.contains(".")) {
            return "";
        }
        return originalName.substring(originalName.lastIndexOf('.')).toLowerCase();
    }
}
