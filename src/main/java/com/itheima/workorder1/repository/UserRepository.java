package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 用户 Repository
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long>,
        JpaSpecificationExecutor<User> {

    /** 根据用户名查询 */
    Optional<User> findByUsername(String username);

    /** 根据邮箱查询 */
    Optional<User> findByEmail(String email);

    /** 判断用户名是否存在 */
    boolean existsByUsername(String username);

    /** 判断邮箱是否存在 */
    boolean existsByEmail(String email);

    /** 判断邮箱是否被其他用户占用 */
    boolean existsByEmailAndIdNot(String email, Long id);

    /** 按用户名模糊查询 */
    List<User> findByUsernameContaining(String keyword);

    /** 按角色和账号状态查询 */
    List<User> findByRoleAndAccountStatus(String role, String accountStatus);

    /** 查询某租户下的全部用户 */
    List<User> findByTenantId(Long tenantId);

    /** 统计某租户的用户数 */
    long countByTenantId(Long tenantId);
}
