package com.itheima.workorder1.approval.business.travel.controller;

import com.itheima.workorder1.approval.business.travel.dto.TravelRequestDTO;
import com.itheima.workorder1.approval.business.travel.dto.TravelRequestVO;
import com.itheima.workorder1.approval.business.travel.service.TravelRequestService;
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

@Slf4j @RestController @RequestMapping("/api/travel") @RequiredArgsConstructor
public class TravelController {
    private final TravelRequestService service;
    private Long uid(Authentication a) { return (Long) a.getPrincipal(); }
    private boolean isAdmin(Authentication a) {
        return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
    }

    @PostMapping("/requests")
    public Result<TravelRequestVO> submit(@Valid @RequestBody TravelRequestDTO dto, Authentication a) {
        return Result.ok(service.submit(dto, uid(a)));
    }
    @GetMapping("/requests")
    public Result<PageResult<TravelRequestVO>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            Authentication a) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (isAdmin(a)) return Result.ok(service.findAllTravels(pageable, keyword, status));
        return Result.ok(service.findMyTravels(uid(a), pageable));
    }
    @GetMapping("/requests/{id}")
    public Result<TravelRequestVO> detail(@PathVariable Long id, Authentication a) {
        return Result.ok(service.findById(id, uid(a)));
    }
}
