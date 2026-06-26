package com.itheima.workorder1.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 静态资源映射 — 让上传的文件能通过 URL 直接访问
 *
 * 例如: http://localhost:8081/uploads/avatar/2026/06/xxx.jpg
 *       映射到 D:/work-order-2/upload/avatar/2026/06/xxx.jpg
 */
@Configuration
public class UploadConfig implements WebMvcConfigurer {

    @Value("${upload.local.path:D:/work-order-2/upload}")
    private String localPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 确保路径以 / 结尾
        String location = localPath.endsWith("/") ? localPath : localPath + "/";
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + location);
    }
}
