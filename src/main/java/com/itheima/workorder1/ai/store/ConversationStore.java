package com.itheima.workorder1.ai.store;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;

/**
 * Redis 对话存储
 * <ul>
 *   <li>chat:conv:{id}      → 消息列表 JSON</li>
 *   <li>chat:conv:{id}:user → 用户画像（姓名、工号、部门、角色）</li>
 * </ul>
 * TTL 24h
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationStore {

    private static final String KEY_PREFIX = "chat:conv:";
    private static final Duration TTL = Duration.ofHours(24);
    private static final int MAX_HISTORY = 30;

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    // ==================== 消息历史 ====================

    public List<Map<String, String>> load(String conversationId) {
        String json = stringRedisTemplate.opsForValue().get(KEY_PREFIX + conversationId);
        if (json == null || json.isEmpty()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, String>>>() {});
        } catch (Exception e) {
            log.warn("[ConvStore] 解析失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    public void append(String conversationId, String role, String content) {
        String key = KEY_PREFIX + conversationId;
        List<Map<String, String>> messages = load(conversationId);
        messages.add(Map.of("role", role, "content", content));
        if (messages.size() > MAX_HISTORY) {
            messages = messages.subList(messages.size() - MAX_HISTORY, messages.size());
        }
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(messages), TTL);
        } catch (Exception e) {
            log.error("[ConvStore] 保存失败: {}", e.getMessage());
        }
    }

    public void delete(String conversationId) {
        stringRedisTemplate.delete(KEY_PREFIX + conversationId);
        stringRedisTemplate.delete(KEY_PREFIX + conversationId + ":user");
    }

    // ==================== 用户画像 ====================

    /**
     * 存储用户画像（姓名、工号、部门、角色），新建会话时调用
     */
    public void setUserProfile(String conversationId, Map<String, String> profile) {
        String key = KEY_PREFIX + conversationId + ":user";
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(profile), TTL);
        } catch (Exception e) {
            log.error("[ConvStore] 保存用户画像失败: {}", e.getMessage());
        }
    }

    /**
     * 获取用户画像
     */
    public Map<String, String> getUserProfile(String conversationId) {
        String key = KEY_PREFIX + conversationId + ":user";
        String json = stringRedisTemplate.opsForValue().get(key);
        if (json == null || json.isEmpty()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    /**
     * 检查是否是新会话（没有历史也没有用户画像）
     */
    public boolean isNewConversation(String conversationId) {
        String json = stringRedisTemplate.opsForValue().get(KEY_PREFIX + conversationId);
        return json == null || json.isEmpty();
    }
}
