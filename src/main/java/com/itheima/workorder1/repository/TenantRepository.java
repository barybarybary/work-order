package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 企业租户 Repository
 */
@Repository
public interface TenantRepository extends JpaRepository<Tenant, Long>,
        JpaSpecificationExecutor<Tenant> {

    /** 根据企业码查询 */
    Optional<Tenant> findByCode(String code);

    /** 判断企业码是否已存在 */
    boolean existsByCode(String code);
}
