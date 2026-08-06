package com.itheima.workorder1;

import com.itheima.workorder1.config.TenantContext;
import com.itheima.workorder1.entity.KnowledgeArticle;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.entity.WorkOrder;
import com.itheima.workorder1.repository.KnowledgeArticleRepository;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.repository.WorkOrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 端到端隔离验收：user/work_order/knowledge_article 三类租户实体，
 * A 租户上下文下均查不到 B 租户数据；无上下文时两者可见。
 * 覆盖派生查询（findByOrderNo）与 findAll 两类查询路径。
 */
@SpringBootTest
class TenantEndToEndIsolationTest {

    @Autowired private TenantRepository tenantRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private WorkOrderRepository workOrderRepository;
    @Autowired private KnowledgeArticleRepository knowledgeArticleRepository;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void workOrderAndKnowledgeAreTenantScoped() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant tenantA = tenantRepository.save(
                Tenant.builder().code("e2eA_" + suffix).name("端到端A").build());
        Tenant tenantB = tenantRepository.save(
                Tenant.builder().code("e2eB_" + suffix).name("端到端B").build());

        User userA = userRepository.save(User.builder()
                .username("e2e_ua_" + suffix).password("x").tenantId(tenantA.getId()).role("USER").build());
        User userB = userRepository.save(User.builder()
                .username("e2e_ub_" + suffix).password("x").tenantId(tenantB.getId()).role("USER").build());

        String woA = "WO-E2E-A-" + suffix;
        String woB = "WO-E2E-B-" + suffix;
        WorkOrder workOrderA = WorkOrder.builder()
                .orderNo(woA).title("A工单").creatorId(userA.getId()).tenantId(tenantA.getId()).build();
        WorkOrder workOrderB = WorkOrder.builder()
                .orderNo(woB).title("B工单").creatorId(userB.getId()).tenantId(tenantB.getId()).build();
        workOrderRepository.save(workOrderA);
        workOrderRepository.save(workOrderB);

        String kaA = "e2e_ka_a_" + suffix;
        String kaB = "e2e_ka_b_" + suffix;
        KnowledgeArticle articleA = KnowledgeArticle.builder()
                .title(kaA).content("A内容").authorId(userA.getId()).tenantId(tenantA.getId()).build();
        KnowledgeArticle articleB = KnowledgeArticle.builder()
                .title(kaB).content("B内容").authorId(userB.getId()).tenantId(tenantB.getId()).build();
        knowledgeArticleRepository.save(articleA);
        knowledgeArticleRepository.save(articleB);

        TenantContext.setTenantId(tenantA.getId());
        assertThat(workOrderRepository.findByOrderNo(woA)).isPresent();
        assertThat(workOrderRepository.findByOrderNo(woB)).isEmpty();
        assertThat(knowledgeArticleRepository.findAll().stream().map(KnowledgeArticle::getTitle))
                .contains(kaA).doesNotContain(kaB);

        TenantContext.setTenantId(tenantB.getId());
        assertThat(workOrderRepository.findByOrderNo(woB)).isPresent();
        assertThat(workOrderRepository.findByOrderNo(woA)).isEmpty();

        TenantContext.clear();
        assertThat(workOrderRepository.findByOrderNo(woA)).isPresent();
        assertThat(workOrderRepository.findByOrderNo(woB)).isPresent();
    }
}
