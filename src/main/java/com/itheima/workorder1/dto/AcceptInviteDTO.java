package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 接受邀请请求（公开）
 */
@Data
public class AcceptInviteDTO {

    @NotBlank(message = "邀请令牌不能为空")
    private String token;

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "账号长度3-50")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 30, message = "密码长度6-30")
    private String password;
}
