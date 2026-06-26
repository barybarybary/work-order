package com.itheima.workorder1.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储服务接口
 * 本地方案和 OSS 方案统一实现此接口
 */
public interface FileStorageService {

    /**
     * 上传文件
     * @param file   上传的文件
     * @param subDir 子目录（如 avatar / order / knowledge）
     * @return 文件访问 URL
     */
    String upload(MultipartFile file, String subDir);

    /**
     * 删除文件
     * @param fileUrl 上传时返回的 URL
     */
    void delete(String fileUrl);
}
