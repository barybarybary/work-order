package com.itheima.workorder1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 企业详情 VO（平台管理用）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantDetailVO {

    private TenantVO tenant;
    private List<UserVO> members;
}
