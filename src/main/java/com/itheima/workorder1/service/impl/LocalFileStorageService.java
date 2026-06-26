package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.service.FileStorageService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

/**
 * 本地文件存储实现
 * 当 upload.mode=local 或不配置时生效
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "upload.mode", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {

    @Value("${upload.local.path:D:/work-order-2/upload}")
    private String basePath;

    @Value("${upload.max-size:5242880}")
    private long maxSize;

    private static final Set<String> ALLOWED_EXT = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "pdf", "doc", "docx", "xls", "xlsx"
    );

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(Path.of(basePath));
            log.info("上传目录已就绪: {}", basePath);
        } catch (IOException e) {
            throw new RuntimeException("无法创建上传目录: " + basePath, e);
        }
    }

    @Override
    public String upload(MultipartFile file, String subDir) {
        // 1. 校验
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("文件为空");
        }
        if (file.getSize() > maxSize) {
            throw new RuntimeException("文件大小不能超过 " + maxSize / 1024 / 1024 + "MB");
        }

        String originalName = file.getOriginalFilename();
        String ext = getExt(originalName);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new RuntimeException("不支持的文件类型: " + ext);
        }

        // 2. 生成存储路径: subDir/yyyy/MM/uuid.ext
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String newName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativePath = subDir + "/" + datePath + "/" + newName;

        Path target = Path.of(basePath, relativePath);

        // 3. 写入
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
            log.info("文件上传成功: {} → {}", originalName, relativePath);
        } catch (IOException e) {
            throw new RuntimeException("文件写入失败", e);
        }

        // 4. 返回访问 URL
        return "/uploads/" + relativePath;
    }

    @Override
    public void delete(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith("/uploads/")) {
            return;
        }
        try {
            Path target = Path.of(basePath, fileUrl.replace("/uploads/", ""));
            boolean deleted = Files.deleteIfExists(target);
            if (deleted) {
                log.info("文件已删除: {}", fileUrl);
            }
        } catch (IOException e) {
            log.warn("文件删除失败: {}", fileUrl, e);
        }
    }

    private String getExt(String filename) {
        if (filename == null) return "";
        int i = filename.lastIndexOf('.');
        return i < 0 ? "" : filename.substring(i + 1).toLowerCase();
    }
}
