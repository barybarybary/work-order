package com.itheima.workorder1.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理员编辑用户请求 DTO
 * 不允许修改用户名和密码（密码有单独的 reset-password 接口）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserDTO {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 部门 */
    private String department;

    /** 角色: ADMIN / USER / ENGINEER */
    @NotBlank(message = "角色不能为空")
    private String role;

    /** 账号状态: ENABLED / DISABLED */
    @NotBlank(message = "账号状态不能为空")
    private String accountStatus;
}
