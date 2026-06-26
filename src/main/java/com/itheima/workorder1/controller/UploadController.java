package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 文件上传 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

    private final FileStorageService fileStorageService;

    /** 单文件上传 */
    @PostMapping
    public Result<String> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam(defaultValue = "common") String dir) {
        return Result.ok(fileStorageService.upload(file, dir));
    }

    /** 批量上传 */
    @PostMapping("/batch")
    public Result<List<String>> uploadBatch(@RequestParam("files") List<MultipartFile> files,
                                            @RequestParam(defaultValue = "common") String dir) {
        List<String> urls = files.stream()
                .map(f -> fileStorageService.upload(f, dir))
                .toList();
        return Result.ok(urls);
    }

    /** 删除文件 */
    @DeleteMapping
    public Result<Void> delete(@RequestBody Map<String, String> body) {
        fileStorageService.delete(body.get("url"));
        return Result.ok();
    }
}
