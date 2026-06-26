package com.itheima.workorder1.service;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.NotificationVO;
import org.springframework.data.domain.Pageable;

/**
 * 消息通知 Service 接口
 */
public interface NotificationService {

    /** 分页查询用户通知（支持类型 + 已读筛选） */
    PageResult<NotificationVO> findByUser(Long userId, Pageable pageable, Boolean isRead, String type);

    /** 标记已读 */
    NotificationVO markRead(Long notificationId, Long userId);

    /** 全部标记已读 */
    void markAllRead(Long userId);

    /** 删除通知 */
    void delete(Long notificationId, Long userId);
}
