package com.itheima.workorder1.ai.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.entity.WorkOrderReport;
import com.itheima.workorder1.repository.WorkOrderReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

/**
 * 历史报表 CRUD 接口
 * <p>
 * 独立于 AI 生成接口，不依赖 AI key 配置，始终可用。
 * </p>
 * <ul>
 *   <li>GET  /api/ai/report/list     — 历史报表列表（分页）</li>
 *   <li>GET  /api/ai/report/{id}     — 报表详情</li>
 *   <li>DELETE /api/ai/report/{id}   — 删除报表</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api/ai/report")
@RequiredArgsConstructor
public class ReportHistoryController {

    private final WorkOrderReportRepository reportRepository;

    /**
     * 历史报表列表（分页，最新在前）
     */
    @GetMapping("/list")
    public Result<PageResult<WorkOrderReport>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        // 未登录则返回空列表
        if (authentication == null || !(authentication.getPrincipal() instanceof Long)) {
            log.info("[历史报表] 未登录用户访问, 返回空列表");
            return Result.ok(PageResult.of(Page.empty()));
        }

        Long userId = (Long) authentication.getPrincipal();
        String role = extractRole(authentication);
        log.info("[历史报表] 列表查询 userId={}, role={}, page={}, size={}", userId, role, page, size);

        Page<WorkOrderReport> reports;
        if ("ADMIN".equalsIgnoreCase(role)) {
            reports = reportRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        } else {
            reports = reportRepository.findByCreatorIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
        }
        log.info("[历史报表] 返回 {} 条, 共 {} 页", reports.getNumberOfElements(), reports.getTotalPages());
        return Result.ok(PageResult.of(reports));
    }

    /**
     * 查看单份报表详情
     */
    @GetMapping("/{id}")
    public Result<WorkOrderReport> detail(@PathVariable Long id) {
        return reportRepository.findById(id)
                .map(Result::ok)
                .orElse(Result.notFound("报表不存在"));
    }

    /**
     * 删除报表
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!reportRepository.existsById(id)) {
            return Result.notFound("报表不存在");
        }
        reportRepository.deleteById(id);
        return Result.ok();
    }

    private String extractRole(Authentication auth) {
        if (auth != null && auth.getAuthorities() != null && !auth.getAuthorities().isEmpty()) {
            for (GrantedAuthority ga : auth.getAuthorities()) {
                return ga.getAuthority().replace("ROLE_", "");
            }
        }
        return "USER";
    }
}
