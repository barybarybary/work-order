package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.OperationLog;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 操作日志响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OperationLogVO {

    private Long id;
    private Long userId;
    private String username;
    private String action;
    private String module;
    private Long targetId;
    private String detail;
    private String ipAddress;
    private LocalDateTime createdAt;

    public static OperationLogVO fromEntity(OperationLog log) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log.getId());
        vo.setUserId(log.getUserId());
        vo.setUsername(log.getUsername());
        vo.setAction(log.getAction());
        vo.setModule(log.getModule());
        vo.setTargetId(log.getTargetId());
        vo.setDetail(log.getDetail());
        vo.setIpAddress(log.getIpAddress());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }
}
