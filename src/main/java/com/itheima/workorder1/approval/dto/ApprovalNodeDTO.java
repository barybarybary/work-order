package com.itheima.workorder1.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 审批节点创建/编辑请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalNodeDTO {

    /** 节点名称 */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 100, message = "节点名称长度不能超过100个字符")
    private String nodeName;

    /** 审批顺序 */
    @NotNull(message = "审批顺序不能为空")
    private Integer sequenceOrder;

    /** 审批人类型 */
    @NotBlank(message = "审批人类型不能为空")
    private String approverType;

    /** 审批人值 */
    private String approverValue;

    /** 签署类型：OR_SIGN-或签, AND_SIGN-会签 */
    @NotBlank(message = "签署类型不能为空")
    private String signType;

    /** 条件表达式 */
    private String conditionExpression;
}
