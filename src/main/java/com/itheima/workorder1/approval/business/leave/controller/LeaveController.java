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

    /** 我的请假列表 */
    @GetMapping("/requests")
    public Result<PageResult<LeaveRequestVO>> myLeaves(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(leaveService.findMyLeaves(currentUserId(authentication), pageable));
    }

    /** 请假详情（含审批进度） */
    @GetMapping("/requests/{id}")
    public Result<LeaveRequestVO> detail(@PathVariable Long id,
                                          Authentication authentication) {
        return Result.ok(leaveService.findById(id, currentUserId(authentication)));
    }
}
