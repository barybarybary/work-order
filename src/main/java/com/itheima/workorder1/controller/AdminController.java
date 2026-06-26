package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.common.MailService;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.service.OperationLogService;
import com.itheima.workorder1.service.UserService;
import com.itheima.workorder1.service.WorkOrderTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员 Controller（仅 ADMIN 角色可访问）
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final MailService mailService;
    private final OperationLogService operationLogService;
    private final WorkOrderTypeService workOrderTypeService;

    // ==================== 用户管理 ====================

    /**
     * 用户列表（分页 + 筛选）
     * @param page    页码，默认 0
     * @param size    每页大小，默认 10
     * @param keyword 搜索关键字（匹配用户名/邮箱）
     * @param role    角色筛选: ADMIN / USER / ENGINEER
     * @param status  状态筛选: ENABLED / DISABLED
     */
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<UserVO>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status) {
        return Result.ok(userService.listUsers(page, size, keyword, role, status));
    }

    /** 管理员创建用户账号（创建成功后邮件通知用户） */
    @PostMapping("/user/create")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> createUser(@Valid @RequestBody CreateUserDTO dto) {
        userService.createUser(dto);
        log.info("管理员创建用户: username={}, role={}", dto.getUsername(), dto.getRole());
        return Result.okMsg("用户创建成功，账号信息已发送至 " + dto.getEmail());
    }

    /** 管理员编辑用户信息 */
    @PutMapping("/user/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateUser(@PathVariable Long id,
                                   @Valid @RequestBody UpdateUserDTO dto) {
        userService.updateUser(id, dto);
        log.info("管理员编辑用户: userId={}", id);
        return Result.okMsg("用户信息已更新");
    }

    /** 管理员删除用户 */
    @DeleteMapping("/user/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        log.info("管理员删除用户: userId={}", id);
        return Result.okMsg("用户已删除");
    }

    /** 管理员切换用户启用/禁用状态 */
    @PutMapping("/user/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> toggleUserStatus(@PathVariable Long id) {
        userService.toggleUserStatus(id);
        log.info("管理员切换用户状态: userId={}", id);
        return Result.okMsg("用户状态已更新");
    }

    /** 管理员重置用户密码 */
    @PutMapping("/user/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO dto) {
        userService.resetPassword(dto.getUserId(), dto.getNewPassword());
        log.info("管理员重置密码: userId={}", dto.getUserId());
        return Result.okMsg("密码已重置");
    }

    // ==================== 工具 ====================

    /** 测试邮件发送 */
    @PostMapping("/test-mail")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> testMail(@RequestParam String email) {
        mailService.sendAccountCreated(email, "测试用户", "test123456");
        return Result.okMsg("测试邮件已发送至 " + email);
    }

    // ==================== 系统日志 ====================

    /** 查询系统操作日志 */
    @GetMapping("/logs")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<OperationLogVO>> listLogs(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String keyword) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(operationLogService.findAll(pageable, module, action, keyword));
    }

    // ==================== 工单类型管理 ====================

    /** 查询所有工单类型 */
    @GetMapping("/work-order-types")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<WorkOrderTypeVO>> listTypes() {
        return Result.ok(workOrderTypeService.findAll());
    }

    /** 新增工单类型 */
    @PostMapping("/work-order-types")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<WorkOrderTypeVO> createType(@Valid @RequestBody WorkOrderTypeDTO dto) {
        return Result.ok(workOrderTypeService.create(dto));
    }

    /** 编辑工单类型 */
    @PutMapping("/work-order-types/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<WorkOrderTypeVO> updateType(@PathVariable Long id,
                                               @Valid @RequestBody WorkOrderTypeDTO dto) {
        return Result.ok(workOrderTypeService.update(id, dto));
    }

    /** 删除工单类型 */
    @DeleteMapping("/work-order-types/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteType(@PathVariable Long id) {
        workOrderTypeService.delete(id);
        return Result.ok();
    }

    /** 切换工单类型启用/禁用状态 */
    @PutMapping("/work-order-types/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<WorkOrderTypeVO> toggleTypeStatus(@PathVariable Long id) {
        return Result.ok(workOrderTypeService.toggleStatus(id));
    }
}
