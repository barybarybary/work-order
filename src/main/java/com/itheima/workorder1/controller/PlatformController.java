package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.TenantDetailVO;
import com.itheima.workorder1.dto.TenantVO;
import com.itheima.workorder1.service.PlatformService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 平台管理 Controller（仅 PLATFORM_ADMIN）
 */
@RestController
@RequestMapping("/api/platform")
@RequiredArgsConstructor
public class PlatformController {

    private final PlatformService platformService;

    /** 企业列表（分页 + 关键字/状态筛选） */
    @GetMapping("/tenants")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public Result<PageResult<TenantVO>> tenants(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status) {
        return Result.ok(platformService.listTenants(page, size, keyword, status));
    }

    /** 企业详情（含成员） */
    @GetMapping("/tenants/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public Result<TenantDetailVO> tenantDetail(@PathVariable Long id) {
        return Result.ok(platformService.getTenantDetail(id));
    }

    /** 启停企业 */
    @PutMapping("/tenants/{id}/toggle-status")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public Result<Void> toggleTenantStatus(@PathVariable Long id) {
        platformService.toggleTenantStatus(id);
        return Result.okMsg("企业状态已更新");
    }
}
