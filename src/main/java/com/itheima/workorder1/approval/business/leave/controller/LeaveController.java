package com.itheima.workorder1.approval.business.leave.controller;

import com.itheima.workorder1.approval.business.leave.dto.LeaveRequestDTO;
import com.itheima.workorder1.approval.business.leave.dto.LeaveRequestVO;
import com.itheima.workorder1.approval.business.leave.service.LeaveRequestService;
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
@RequestMapping("/api/leave")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveRequestService leaveService;

    private Long currentUserId(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    /** 提交请假申请 */
    @PostMapping("/requests")
    public Result<LeaveRequestVO> submit(@Valid @RequestBody LeaveRequestDTO dto,
                                          Authentication authentication) {
        return Result.ok(leaveService.submit(dto, currentUserId(authentication)));
    }

    /** 请假列表（普通用户看自己的，管理员看全部） */
    @GetMapping("/requests")
    public Result<PageResult<LeaveRequestVO>> listLeaves(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String leaveType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return Result.ok(leaveService.findAllLeaves(pageable, leaveType, status, keyword));
        }
        return Result.ok(leaveService.findMyLeaves(currentUserId(authentication), pageable));
    }

    /** 请假详情（含审批进度） */
    @GetMapping("/requests/{id}")
    public Result<LeaveRequestVO> detail(@PathVariable Long id,
                                          Authentication authentication) {
        return Result.ok(leaveService.findById(id, currentUserId(authentication)));
    }
}
