package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.DashboardVO;
import com.itheima.workorder1.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * 数据看板 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /** 查询看板数据 */
    @GetMapping
    public Result<DashboardVO> data(
            @RequestParam(defaultValue = "USER") String role,
            Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return Result.ok(dashboardService.getDashboard(role, userId));
    }
}
