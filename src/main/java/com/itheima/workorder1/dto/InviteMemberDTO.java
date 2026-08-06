package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 邀请成员请求
 */
@Data
public class InviteMemberDTO {

    @NotBlank(message = "邮箱不能为空")
    private String email;

    @NotBlank(message = "角色不能为空")
    private String role;
}
