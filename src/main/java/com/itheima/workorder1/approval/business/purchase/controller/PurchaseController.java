package com.itheima.workorder1.approval.business.purchase.controller;

import com.itheima.workorder1.approval.business.purchase.dto.PurchaseRequestDTO;
import com.itheima.workorder1.approval.business.purchase.dto.PurchaseRequestVO;
import com.itheima.workorder1.approval.business.purchase.service.PurchaseRequestService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j @RestController @RequestMapping("/api/purchase") @RequiredArgsConstructor
public class PurchaseController {
    private final PurchaseRequestService service;
    private Long uid(Authentication a) { return (Long) a.getPrincipal(); }
    private boolean isAdmin(Authentication a) {
        return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
    }

    @PostMapping("/requests")
    public Result<PurchaseRequestVO> submit(@Valid @RequestBody PurchaseRequestDTO dto, Authentication a) {
        return Result.ok(service.submit(dto, uid(a)));
    }
    @GetMapping("/requests")
    public Result<PageResult<PurchaseRequestVO>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            Authentication a) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (isAdmin(a)) return Result.ok(service.findAllPurchases(pageable, keyword, status));
        return Result.ok(service.findMyPurchases(uid(a), pageable));
    }
    @GetMapping("/requests/{id}")
    public Result<PurchaseRequestVO> detail(@PathVariable Long id, Authentication a) {
        return Result.ok(service.findById(id, uid(a)));
    }
}
