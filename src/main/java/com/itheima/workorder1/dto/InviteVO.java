package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.Invite;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 邀请信息 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InviteVO {

    private Long id;
    private String email;
    private String role;
    private String status;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    public static InviteVO fromEntity(Invite invite) {
        return new InviteVO(
                invite.getId(),
                invite.getEmail(),
                invite.getRole(),
                invite.getStatus(),
                invite.getExpiresAt(),
                invite.getCreatedAt()
        );
    }
}
