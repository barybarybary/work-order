package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户信息响应 VO（脱敏，不含密码）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserVO {

    private Long id;
    private String username;
    private String email;
    private String department;
    private String role;
    private Long tenantId;
    private String accountStatus;
    private String phone;
    private String avatar;
    private LocalDateTime createdAt;

    public static UserVO fromEntity(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setDepartment(user.getDepartment());
        vo.setRole(user.getRole());
        vo.setTenantId(user.getTenantId());
        vo.setAccountStatus(user.getAccountStatus());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }
}
