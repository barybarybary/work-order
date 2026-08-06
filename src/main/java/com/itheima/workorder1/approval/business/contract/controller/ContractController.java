package com.itheima.workorder1.approval.business.contract.controller;

import com.itheima.workorder1.approval.business.contract.dto.ContractRequestDTO;
import com.itheima.workorder1.approval.business.contract.dto.ContractRequestVO;
import com.itheima.workorder1.approval.business.contract.service.ContractRequestService;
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

@Slf4j
@RestController
@RequestMapping("/api/contract")
@RequiredArgsConstructor
public class ContractController {

    private final ContractRequestService contractService;

    private Long currentUserId(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    /** 提交合同审批 */
    @PostMapping("/requests")
    public Result<ContractRequestVO> submit(@Valid @RequestBody ContractRequestDTO dto,
                                            Authentication authentication) {
        return Result.ok(contractService.submit(dto, currentUserId(authentication)));
    }

    /** 我的合同列表 */
    @GetMapping("/requests")
    public Result<PageResult<ContractRequestVO>> myContracts(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(contractService.findMyContracts(currentUserId(authentication), pageable));
    }

    /** 全部合同（管理员） — 必须放在 /{id} 前面，否则 "all" 会被当作 {id} */
    @GetMapping("/requests/all")
    public Result<PageResult<ContractRequestVO>> all(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(contractService.findAll(pageable, status));
    }

    /** 合同详情 */
    @GetMapping("/requests/{id}")
    public Result<ContractRequestVO> detail(@PathVariable Long id,
                                            Authentication authentication) {
        return Result.ok(contractService.findById(id, currentUserId(authentication)));
    }
}
