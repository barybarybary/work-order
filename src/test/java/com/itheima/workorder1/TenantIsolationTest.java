package com.itheima.workorder1;

import com.itheima.workorder1.config.TenantContext;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 租户隔离集成测试：依赖本地 MySQL + Redis（与开发环境一致）。
 * 用随机后缀保证可重复运行。
 */
@SpringBootTest
class TenantIsolationTest {

    @Autowired
    private TenantRepository tenantRepository;
    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void userRepositoryQueriesAreTenantScoped() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String userA = "iso_a_" + suffix;
        String userB = "iso_b_" + suffix;

        Tenant tenantA = tenantRepository.save(
                Tenant.builder().code("isoA_" + suffix).name("隔离A").build());
        Tenant tenantB = tenantRepository.save(
                Tenant.builder().code("isoB_" + suffix).name("隔离B").build());

        userRepository.save(User.builder()
                .username(userA).password("x").tenantId(tenantA.getId()).role("USER").build());
        userRepository.save(User.builder()
                .username(userB).password("x").tenantId(tenantB.getId()).role("USER").build());

        TenantContext.setTenantId(tenantA.getId());
        List<String> namesA = userRepository.findAll().stream().map(User::getUsername).toList();
        assertThat(namesA).contains(userA).doesNotContain(userB);

        TenantContext.setTenantId(tenantB.getId());
        List<String> namesB = userRepository.findAll().stream().map(User::getUsername).toList();
        assertThat(namesB).contains(userB).doesNotContain(userA);

        TenantContext.clear();
        List<String> namesAll = userRepository.findAll().stream().map(User::getUsername).toList();
        assertThat(namesAll).contains(userA, userB);
    }
}
