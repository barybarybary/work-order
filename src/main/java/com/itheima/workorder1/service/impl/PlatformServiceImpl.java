package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.TenantDetailVO;
import com.itheima.workorder1.dto.TenantVO;
import com.itheima.workorder1.dto.UserVO;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.PlatformService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 平台管理 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformServiceImpl implements PlatformService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;

    @Override
    public PageResult<TenantVO> listTenants(int page, int size, String keyword, String status) {
        Specification<Tenant> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.isNotBlank(keyword)) {
                String pattern = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), pattern),
                        cb.like(root.get("code"), pattern)));
            }
            if (StringUtils.isNotBlank(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<TenantVO> voPage = tenantRepository.findAll(spec, pageable)
                .map(t -> {
                    TenantVO vo = TenantVO.fromEntity(t);
                    vo.setMemberCount(userRepository.countByTenantId(t.getId()));
                    return vo;
                });
        return PageResult.of(voPage);
    }

    @Override
    public TenantDetailVO getTenantDetail(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("企业不存在: id=" + tenantId));
        List<UserVO> members = userRepository.findByTenantId(tenantId).stream()
                .filter(u -> !"PLATFORM_ADMIN".equals(u.getRole()))
                .map(UserVO::fromEntity)
                .toList();
        return new TenantDetailVO(TenantVO.fromEntity(tenant), members);
    }

    @Override
    @Transactional
    public void toggleTenantStatus(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("企业不存在: id=" + tenantId));
        String newStatus = "ACTIVE".equals(tenant.getStatus()) ? "SUSPENDED" : "ACTIVE";
        tenant.setStatus(newStatus);
        tenantRepository.save(tenant);
        log.info("切换企业状态: tenantId={}, status={}", tenantId, newStatus);
    }
}
