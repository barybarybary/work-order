package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.Tenant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 企业租户信息 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantVO {

    private Long id;
    private String code;
    private String name;
    private String status;
    private String packageLevel;
    private Long memberCount;
    private LocalDateTime createdAt;

    public static TenantVO fromEntity(Tenant tenant) {
        return new TenantVO(
                tenant.getId(),
                tenant.getCode(),
                tenant.getName(),
                tenant.getStatus(),
                tenant.getPackageLevel(),
                null,
                tenant.getCreatedAt()
        );
    }
}
