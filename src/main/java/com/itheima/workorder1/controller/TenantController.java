package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 企业租户 Controller
 * <ul>
 *   <li>POST /api/tenant/register — 企业注册（公开）</li>
 *   <li>POST /api/tenant/invite/accept — 接受邀请（公开）</li>
 *   <li>POST /api/tenant/invite — 邀请成员（企业管理员）</li>
 *   <li>GET  /api/tenant/members — 成员列表（企业管理员）</li>
 *   <li>GET  /api/tenant/info — 企业信息（企业管理员）</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    /** 企业注册（公开） */
    @PostMapping("/register")
    public Result<TenantVO> register(@Valid @RequestBody RegisterOrgDTO dto) {
        return Result.ok("企业注册成功", tenantService.register(dto));
    }

    /** 接受邀请加入企业（公开） */
    @PostMapping("/invite/accept")
    public Result<Void> acceptInvite(@Valid @RequestBody AcceptInviteDTO dto) {
        tenantService.acceptInvite(dto);
        return Result.okMsg("加入成功，请登录");
    }

    // ==================== 企业管理员 ====================

    /** 邀请成员 */
    @PostMapping("/invite")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<InviteVO> invite(@Valid @RequestBody InviteMemberDTO dto) {
        return Result.ok(tenantService.inviteMember(dto));
    }

    /** 邀请列表 */
    @GetMapping("/invites")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<InviteVO>> invites() {
        return Result.ok(tenantService.listInvites());
    }

    /** 撤销邀请 */
    @DeleteMapping("/invite/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> revokeInvite(@PathVariable Long id) {
        tenantService.revokeInvite(id);
        return Result.okMsg("已撤销邀请");
    }

    /** 成员列表 */
    @GetMapping("/members")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<UserVO>> members() {
        return Result.ok(tenantService.listMembers());
    }

    /** 修改成员角色 */
    @PutMapping("/members/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateMemberRole(@PathVariable Long id,
                                         @Valid @RequestBody UpdateMemberRoleDTO dto) {
        tenantService.updateMemberRole(id, dto.getRole());
        return Result.okMsg("角色已更新");
    }

    /** 启停成员 */
    @PutMapping("/members/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> toggleMemberStatus(@PathVariable Long id) {
        tenantService.toggleMemberStatus(id);
        return Result.okMsg("状态已更新");
    }

    /** 企业信息 */
    @GetMapping("/info")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<TenantVO> info() {
        return Result.ok(tenantService.getCurrentTenantInfo());
    }

    /** 更新企业信息 */
    @PutMapping("/info")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateInfo(@Valid @RequestBody TenantInfoDTO dto) {
        tenantService.updateCurrentTenantInfo(dto);
        return Result.okMsg("企业信息已更新");
    }
}
