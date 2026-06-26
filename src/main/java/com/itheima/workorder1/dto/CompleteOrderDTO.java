package com.itheima.workorder1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 完成/驳回工单请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompleteOrderDTO {

    /** 处理方案（完成时必填） */
    private String resolution;

    /** 驳回或拒绝原因 */
    private String remark;
}
