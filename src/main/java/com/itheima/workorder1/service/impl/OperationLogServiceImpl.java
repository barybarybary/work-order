package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.OperationLogVO;
import com.itheima.workorder1.entity.OperationLog;
import com.itheima.workorder1.repository.OperationLogRepository;
import com.itheima.workorder1.service.OperationLogService;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogRepository operationLogRepository;

    @Override
    public PageResult<OperationLogVO> findAll(Pageable pageable, String module, String action, String keyword) {
        Specification<OperationLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (module != null && !module.isEmpty()) {
                predicates.add(cb.equal(root.get("module"), module));
            }
            if (action != null && !action.isEmpty()) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (keyword != null && !keyword.isEmpty()) {
                Predicate usernameLike = cb.like(root.get("username"), "%" + keyword + "%");
                Predicate detailLike = cb.like(root.get("detail"), "%" + keyword + "%");
                predicates.add(cb.or(usernameLike, detailLike));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<OperationLog> page = operationLogRepository.findAll(spec, pageable);
        return PageResult.of(page.map(OperationLogVO::fromEntity));
    }

    @Override
    public void log(Long userId, String username, String action, String module, Long targetId, String detail) {
        try {
            operationLogRepository.save(OperationLog.builder()
                    .userId(userId)
                    .username(username)
                    .action(action)
                    .module(module)
                    .targetId(targetId)
                    .detail(detail)
                    .ipAddress(getClientIp())
                    .build());
        } catch (Exception e) {
            log.warn("操作日志写入失败: action={}", action, e);
        }
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank()) ip = request.getHeader("X-Real-IP");
            if (ip == null || ip.isBlank()) ip = request.getRemoteAddr();
            return ip != null && ip.length() > 45 ? ip.substring(0, 45) : ip;
        } catch (Exception e) {
            return null;
        }
    }
}
