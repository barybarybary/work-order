package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.service.UserService;
import com.itheima.workorder1.service.WorkOrderTypeService;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * 用户 Controller（登录 / 登出 / 个人信息 / 修改密码）
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final WorkOrderTypeService workOrderTypeService;

    private static final String SESSION_USER_ID = "userId";

    /** 用户登录（Session + Token 双写） */
    @PostMapping("/login")
    public Result<LoginResult> login(@Valid @RequestBody LoginDTO dto,
                                     HttpServletRequest request) {
        LoginResult result = userService.login(dto);

        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_USER_ID, result.getUser().getId());
        session.setMaxInactiveInterval(24 * 60 * 60);

        log.info("Session 已创建: sessionId={}, userId={}",
                session.getId(), result.getUser().getId());
        return Result.ok("登录成功", result);
    }

    /** 用户登出 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            userService.removeToken(authHeader.substring(7));
        }

        return Result.okMsg("已退出登录");
    }

    /** 修改密码 */
    @PutMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto,
                                       Authentication authentication) {
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            return Result.badRequest("两次输入的新密码不一致");
        }
        Long userId = (Long) authentication.getPrincipal();
        userService.changePassword(userId, dto.getOldPassword(), dto.getNewPassword());
        return Result.okMsg("密码修改成功");
    }

    /** 获取当前用户信息 */
    @GetMapping("/me")
    public Result<UserVO> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return Result.unauthorized(null);
        }
        Long userId = (Long) authentication.getPrincipal();
        return Result.ok(userService.findById(userId));
    }

    /** 根据 ID 查询用户 */
    @GetMapping("/{id}")
    public Result<UserVO> getById(@PathVariable Long id) {
        return Result.ok(userService.findById(id));
    }

    /** 用户自行更新个人信息 */
    @PutMapping("/me")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO dto,
                                         Authentication authentication) {
        return Result.ok(userService.updateProfile((Long) authentication.getPrincipal(), dto));
    }

    /** 查询所有启用的工程师列表 */
    @GetMapping("/engineers")
    public Result<List<UserVO>> listEngineers() {
        return Result.ok(userService.findEngineers());
    }

    /** 获取当前用户部门可用的工单类型 */
    @GetMapping("/work-order-types")
    public Result<List<WorkOrderTypeVO>> myWorkOrderTypes(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return Result.ok(workOrderTypeService.findByUserDept(userId));
    }
}
