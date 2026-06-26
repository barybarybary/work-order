package com.itheima.workorder1.approval.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 审批操作请求 DTO（同意/驳回共用）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalActionDTO {

    /** 审批意见 */
    @Size(max = 500, message = "审批意见不能超过500个字符")
    private String comment;
}
