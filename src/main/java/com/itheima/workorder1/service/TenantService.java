package com.itheima.workorder1.service;

import com.itheima.workorder1.dto.*;

import java.util.List;

/**
 * 企业租户 Service（企业注册 / 成员邀请 / 成员管理 / 企业信息）
 */
public interface TenantService {

    /** 企业注册（公开）：建租户 + 建企业管理员 */
    TenantVO register(RegisterOrgDTO dto);

    /** 获取当前企业信息 */
    TenantVO getCurrentTenantInfo();

    /** 更新当前企业信息 */
    void updateCurrentTenantInfo(TenantInfoDTO dto);

    /** 邀请成员（企业管理员） */
    InviteVO inviteMember(InviteMemberDTO dto);

    /** 当前企业的邀请列表 */
    List<InviteVO> listInvites();

    /** 撤销邀请 */
    void revokeInvite(Long inviteId);

    /** 接受邀请加入企业（公开，按 token） */
    void acceptInvite(AcceptInviteDTO dto);

    /** 当前企业的成员列表 */
    List<UserVO> listMembers();

    /** 修改成员角色 */
    void updateMemberRole(Long userId, String role);

    /** 启停成员 */
    void toggleMemberStatus(Long userId);
}
