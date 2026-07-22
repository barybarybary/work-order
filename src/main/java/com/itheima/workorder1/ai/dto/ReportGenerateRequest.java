package com.itheima.workorder1.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 周报生成请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportGenerateRequest {

    /** 起始日期（yyyy-MM-dd），默认本周一 */
    private String startDate;

    /** 截止日期（yyyy-MM-dd），默认今天 */
    private String endDate;

    /**
     * 报表范围
     * PERSONAL  - 个人工单报告
     * DEPARTMENT - 部门工单报告
     * ALL       - 全公司工单报告
     */
    private String scope;
}
