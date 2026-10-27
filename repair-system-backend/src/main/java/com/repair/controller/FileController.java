package com.repair.controller;

import com.repair.common.Result;
import com.repair.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 文件上传接口
 */
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class FileController {

    private static final Set<String> ALLOWED_EXT = new HashSet<>(
            Arrays.asList(".jpg", ".jpeg", ".png", ".gif", ".webp"));
    private static final long MAX_SIZE = 10L * 1024 * 1024;

    private final FileStorageService fileStorageService;

    /**
     * POST /api/upload/image — 上传报修现场图片
     * 表单字段名：file
     */
    @PostMapping("/image")
    public Result<Map<String, Object>> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            return Result.error("图片不能超过 10MB");
        }

        String name = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String lower = name.toLowerCase();
        String ext = lower.contains(".") ? lower.substring(lower.lastIndexOf('.')) : "";
        if (!ALLOWED_EXT.contains(ext)) {
            return Result.error("仅支持 jpg / jpeg / png / gif / webp 格式");
        }

        try {
            String url = fileStorageService.store(file);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", url);
            data.put("name", name);
            data.put("size", file.getSize());
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }
}
