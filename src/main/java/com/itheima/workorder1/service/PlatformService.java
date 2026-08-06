package com.itheima.workorder1.service;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.TenantDetailVO;
import com.itheima.workorder1.dto.TenantVO;

/**
 * 平台管理 Service（仅 PLATFORM_ADMIN）
 */
public interface PlatformService {

    /** 分页查询企业列表（含成员数） */
    PageResult<TenantVO> listTenants(int page, int size, String keyword, String status);

    /** 企业详情（含成员列表） */
    TenantDetailVO getTenantDetail(Long tenantId);

    /** 启停企业 */
    void toggleTenantStatus(Long tenantId);
}
