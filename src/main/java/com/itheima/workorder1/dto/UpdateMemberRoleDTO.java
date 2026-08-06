package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 修改成员角色请求
 */
@Data
public class UpdateMemberRoleDTO {

    @NotBlank(message = "角色不能为空")
    private String role;
}
