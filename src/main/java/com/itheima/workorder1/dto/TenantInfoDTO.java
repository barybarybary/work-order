package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 企业信息更新请求
 */
@Data
public class TenantInfoDTO {

    @NotBlank(message = "企业名称不能为空")
    private String name;
}
