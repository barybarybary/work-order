package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.NotificationVO;
import com.itheima.workorder1.entity.Notification;
import com.itheima.workorder1.repository.NotificationRepository;
import com.itheima.workorder1.service.NotificationService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 消息通知 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    public PageResult<NotificationVO> findByUser(Long userId, Pageable pageable, Boolean isRead, String type) {
        Specification<Notification> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (isRead != null) {
                predicates.add(cb.equal(root.get("isRead"), isRead));
            }
            if (type != null && !type.isEmpty()) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Notification> page = notificationRepository.findAll(spec, pageable);
        return PageResult.of(page.map(NotificationVO::fromEntity));
    }

    @Override
    @Transactional
    public NotificationVO markRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("通知不存在: id=" + notificationId));
        if (!n.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作他人的通知");
        }
        n.setIsRead(true);
        n = notificationRepository.save(n);
        return NotificationVO.fromEntity(n);
    }

    @Override
    @Transactional
    public void markAllRead(Long userId) {
        int count = notificationRepository.markAllRead(userId);
        log.info("全部已读: userId={}, count={}", userId, count);
    }

    @Override
    @Transactional
    public void delete(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("通知不存在: id=" + notificationId));
        if (!n.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作他人的通知");
        }
        notificationRepository.delete(n);
        log.info("通知已删除: id={}", notificationId);
    }
}
