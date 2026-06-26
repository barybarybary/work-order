package com.itheima.workorder1.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户自行更新个人信息请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileDTO {

    @Email(message = "邮箱格式不正确")
    private String email;

    @Size(max = 20, message = "手机号长度不能超过20个字符")
    private String phone;

    @Size(max = 255, message = "头像URL长度不能超过255个字符")
    private String avatar;

    @Size(max = 50, message = "部门长度不能超过50个字符")
    private String department;
}
