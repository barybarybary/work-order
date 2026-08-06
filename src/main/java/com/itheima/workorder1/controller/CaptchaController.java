package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.CaptchaVO;
import com.itheima.workorder1.dto.LoginDTO;
import com.itheima.workorder1.dto.LoginResult;
import com.itheima.workorder1.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 向后兼容 Controller — 兼容旧客户端 /api/auth/* 路径
 */
@RestController
@RequiredArgsConstructor
public class CaptchaController {

    private final UserService userService;

    @GetMapping("/api/auth/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.ok(userService.generateCaptcha());
    }

    /** 兼容旧客户端 POST /api/auth/login */
    @PostMapping("/api/auth/login")
    public Result<LoginResult> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok("登录成功", userService.login(dto));
    }
}
