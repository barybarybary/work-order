package com.itheima.workorder1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应
 */
@Data
@AllArgsConstructor
public class LoginResult {
    /** JWT/Token */
    private String token;
    /** Refresh Token */
    private String refreshToken;
    /** 用户信息 */
    private UserVO user;
}
