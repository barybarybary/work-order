package com.itheima.workorder1.config;

import jakarta.persistence.EntityManager;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 租户隔离强制切面
 * <p>
 * 在任意 Repository 方法执行前启用 Hibernate {@code @Filter("tenantFilter")}，
 * 保证所有查询自动追加 {@code tenant_id = ?}；TenantContext 为空（平台管理员）时放行。
 * <p>
 * 关键点：Hibernate Filter 必须启用在该查询实际使用的 Session 上。本应用
 * {@code open-in-view=false}，无外层事务时 Repository 每次调用会新建 Session；
 * 因此无事务时用 TransactionTemplate 先开一个事务，保证"启用过滤器"与"执行查询"
 * 在同一 Session 上。
 */
@Aspect
@Component
public class TenantFilterAspect {

    private static final String FILTER_NAME = "tenantFilter";
    private static final Logger log = LoggerFactory.getLogger(TenantFilterAspect.class);

    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    public TenantFilterAspect(EntityManager entityManager,
                              PlatformTransactionManager transactionManager) {
        this.entityManager = entityManager;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Around("execution(* com.itheima.workorder1..*Repository.*(..))")
    public Object applyTenantFilter(ProceedingJoinPoint pjp) throws Throwable {
        // 调用方已有事务：直接在当前事务 Session 上启用过滤器
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            enableOrDisableFilter();
            return pjp.proceed();
        }
        // 无外层事务：包一层事务，确保过滤器的 Session 与查询的 Session 一致
        Object[] result = new Object[1];
        Throwable[] thrown = new Throwable[1];
        transactionTemplate.execute(status -> {
            try {
                enableOrDisableFilter();
                result[0] = pjp.proceed();
            } catch (Throwable t) {
                thrown[0] = t;
            }
            return null;
        });
        if (thrown[0] != null) {
            if (thrown[0] instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(thrown[0]);
        }
        return result[0];
    }

    private void enableOrDisableFilter() {
        Long tenantId = TenantContext.getTenantId();
        Session session = entityManager.unwrap(Session.class);
        if (tenantId != null) {
            session.enableFilter(FILTER_NAME).setParameter("tenantId", tenantId);
            log.debug("TenantFilterAspect enabled tenantId={} on {}", tenantId,
                    session.getClass().getSimpleName());
        } else {
            session.disableFilter(FILTER_NAME);
            log.debug("TenantFilterAspect disabled tenant filter (no tenant context)");
        }
    }
}
