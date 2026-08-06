package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 企业注册请求
 */
@Data
public class RegisterOrgDTO {

    @NotBlank(message = "企业名称不能为空")
    @Size(max = 100, message = "企业名称最长100字符")
    private String orgName;

    @NotBlank(message = "管理员账号不能为空")
    @Size(min = 3, max = 50, message = "账号长度3-50")
    private String adminUsername;

    @NotBlank(message = "管理员密码不能为空")
    @Size(min = 6, max = 30, message = "密码长度6-30")
    private String adminPassword;

    private String adminEmail;
}
