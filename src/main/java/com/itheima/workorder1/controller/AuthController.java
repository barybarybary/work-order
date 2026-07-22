package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 认证 Controller — JWT 登录 / 登出 / 校验 / 刷新 / 验证码
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 用户登录 */
    @PostMapping("/login")
    public Result<LoginResult> login(@Valid @RequestBody LoginDTO dto) {
        LoginResult result = authService.login(dto);
        log.info("用户登录成功: userId={}, username={}",
                result.getUser().getId(), result.getUser().getUsername());
        return Result.ok("登录成功", result);
    }

    /** 用户登出 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            authService.logout(authHeader.substring(7));
        }
        return Result.okMsg("已退出登录");
    }

    /** 校验 Token 有效性 */
    @GetMapping("/validate")
    public Result<UserVO> validate(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.unauthorized(null);
        }
        try {
            UserVO user = authService.validate(authHeader.substring(7));
            return Result.ok(user);
        } catch (Exception e) {
            return Result.unauthorized(null);
        }
    }

    /** 刷新 Access Token */
    @PostMapping("/refresh")
    public Result<LoginResult> refresh(@Valid @RequestBody RefreshRequest req) {
        LoginResult result = authService.refresh(req.getRefreshToken());
        return Result.ok("Token 已刷新", result);
    }

    /** 获取图形验证码 */
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        CaptchaVO vo = authService.generateCaptcha();
        return Result.ok(vo);
    }
}
