package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.Invite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 成员邀请 Repository
 */
@Repository
public interface InviteRepository extends JpaRepository<Invite, Long> {

    /** 根据邀请令牌查询 */
    Optional<Invite> findByToken(String token);

    /** 查询某租户的全部邀请（按创建时间倒序） */
    List<Invite> findByTenantIdOrderByCreatedAtDesc(Long tenantId);

    /** 判断某租户某邮箱是否已有待接受的邀请 */
    boolean existsByTenantIdAndEmailAndStatus(Long tenantId, String email, String status);
}
