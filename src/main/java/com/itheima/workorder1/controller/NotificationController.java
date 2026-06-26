package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.NotificationVO;
import com.itheima.workorder1.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * 消息通知 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    private Long currentUserId(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    /** 查询通知列表（支持类型 + 已读筛选） */
    @GetMapping
    public Result<PageResult<NotificationVO>> list(
            Authentication authentication,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(required = false) String type) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(notificationService.findByUser(currentUserId(authentication), pageable, isRead, type));
    }

    /** 标记已读 */
    @PutMapping("/{id}/read")
    public Result<NotificationVO> markRead(@PathVariable Long id,
                                           Authentication authentication) {
        return Result.ok(notificationService.markRead(id, currentUserId(authentication)));
    }

    /** 全部标记已读 */
    @PutMapping("/read-all")
    public Result<Void> markAllRead(Authentication authentication) {
        notificationService.markAllRead(currentUserId(authentication));
        return Result.ok();
    }

    /** 删除通知 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               Authentication authentication) {
        notificationService.delete(id, currentUserId(authentication));
        return Result.ok();
    }
}
