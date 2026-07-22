package com.itheima.workorder1.service;

import com.itheima.workorder1.dto.*;

/**
 * 认证服务接口
 */
public interface AuthService {

    /** 用户登录 */
    LoginResult login(LoginDTO dto);

    /** 用户登出（销毁 token） */
    void logout(String token);

    /** 刷新 Access Token */
    LoginResult refresh(String refreshToken);

    /** 校验 Token 有效性，返回当前用户信息 */
    UserVO validate(String token);

    /** 生成图形验证码 */
    CaptchaVO generateCaptcha();

    /** 获取 Token 对应的 userId（供 Filter 使用） */
    Long getUserIdByToken(String token);

    /** 检查 Token 是否在黑名单中 */
    boolean isBlacklisted(String token);
}
