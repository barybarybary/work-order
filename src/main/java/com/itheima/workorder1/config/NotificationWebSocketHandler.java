package com.itheima.workorder1.config;

import com.itheima.workorder1.dto.NotificationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * 消息通知 WebSocket 推送处理器
 * 在创建通知后实时推送给前端，替代轮询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWebSocketHandler {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 推送新通知给指定用户
     *
     * @param userId       目标用户 ID
     * @param notification 通知内容
     */
    public void pushNotification(Long userId, NotificationVO notification) {
        try {
            messagingTemplate.convertAndSend("/topic/notifications/" + userId, notification);
            log.debug("WebSocket 通知已推送: userId={}, type={}", userId,
                    notification != null ? notification.getType() : "null");
        } catch (Exception e) {
            log.warn("WebSocket 通知推送失败: userId={}", userId, e);
        }
    }

    /**
     * 推送未读数量给指定用户
     *
     * @param userId      目标用户 ID
     * @param unreadCount 未读通知数量
     */
    public void pushUnreadCount(Long userId, long unreadCount) {
        try {
            messagingTemplate.convertAndSend("/topic/notifications/unread-count/" + userId,
                    new UnreadCountPayload(unreadCount));
            log.debug("WebSocket 未读数已推送: userId={}, count={}", userId, unreadCount);
        } catch (Exception e) {
            log.warn("WebSocket 未读数推送失败: userId={}", userId, e);
        }
    }

    /**
     * 同时推送通知和未读数量（便捷方法）
     *
     * @param userId       目标用户 ID
     * @param notification 通知内容
     * @param unreadCount  未读通知数量
     */
    public void pushNotificationWithCount(Long userId, NotificationVO notification, long unreadCount) {
        pushNotification(userId, notification);
        pushUnreadCount(userId, unreadCount);
    }

    /** 未读数量 DTO */
    public record UnreadCountPayload(long count) {}
}
