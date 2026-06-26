package com.itheima.workorder1.ai.controller;

import com.itheima.workorder1.ai.dto.ChatRequest;
import com.itheima.workorder1.ai.store.ConversationStore;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.UserVO;
import com.itheima.workorder1.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * AI Agent 对话接口
 * <ul>
 *   <li>POST /api/ai/chat — 普通对话</li>
 *   <li>POST /api/ai/chat/stream — SSE 流式对话（聊天用这个）</li>
 *   <li>GET /api/ai/conversations/{id} — 加载历史</li>
 *   <li>DELETE /api/ai/conversations/{id} — 删除会话</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final ChatClient chatClient;
    private final ConversationStore conversationStore;
    private final UserService userService;

    // ======================== 普通对话 ========================

    /**
     * 普通对话（非流式），适合简单 Q&A
     */
    @PostMapping("/chat")
    public Result<String> chat(@Valid @RequestBody ChatRequest request,
                               Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        log.info("[AI Chat] userId={}, message={}", userId, request.getMessage());

        String reply = chatClient.prompt()
                .user(request.getMessage())
                .call()
                .content();

        log.info("[AI Chat] reply length={}", reply != null ? reply.length() : 0);
        return Result.ok(reply);
    }

    // ======================== SSE 流式对话 ========================

    /**
     * SSE 流式对话（聊天核心接口）
     * <p>
     * 事件格式：
     * <pre>
     * event:start     → 会话已创建，data: {"conversationId":"xxx","user":{"username":"...","department":"..."}}
     * event:chunk     → AI 回复片段，data: 纯文本
     * event:done      → 回复完成，data: {"conversationId":"xxx"}
     * event:error     → 出错，data: 错误信息
     * </pre>
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody ChatRequest request,
                                 Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        SseEmitter emitter = new SseEmitter(300_000L);

        // 会话 ID：传了就用已有的，没传就新建
        String conversationId = request.getConversationId();
        boolean isNew = (conversationId == null || conversationId.isBlank());
        if (isNew) {
            conversationId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        }

        log.info("[AI Stream] userId={}, convId={}, isNew={}, message={}", userId, conversationId, isNew, request.getMessage());

        // 新会话：写入用户画像到 Redis
        if (isNew || conversationStore.isNewConversation(conversationId)) {
            UserVO user = userService.findById(userId);
            conversationStore.setUserProfile(conversationId, Map.of(
                    "id", String.valueOf(user.getId()),
                    "username", user.getUsername(),
                    "department", user.getDepartment() != null ? user.getDepartment() : "未分配",
                    "role", user.getRole()
            ));
        }

        // 加载用户画像
        Map<String, String> profile = conversationStore.getUserProfile(conversationId);
        String userContext = String.format(
                "【当前用户】姓名：%s，工号：%s，部门：%s，角色：%s",
                profile.getOrDefault("username", "未知"),
                profile.getOrDefault("id", "未知"),
                profile.getOrDefault("department", "未知"),
                profile.getOrDefault("role", "未知")
        );

        // 加载历史消息 + 用户画像作为上下文
        List<Map<String, String>> history = conversationStore.load(conversationId);
        List<Message> historyMessages = new ArrayList<>();
        // 第一条消息注入用户上下文（让 AI 知道在跟谁说话）
        historyMessages.add(new SystemMessage(userContext));
        for (Map<String, String> msg : history) {
            if ("user".equals(msg.get("role"))) {
                historyMessages.add(new UserMessage(msg.get("content")));
            } else if ("assistant".equals(msg.get("role"))) {
                historyMessages.add(new AssistantMessage(msg.get("content")));
            }
        }

        // 保存用户消息到 Redis
        conversationStore.append(conversationId, "user", request.getMessage());

        final String finalConvId = conversationId;

        CompletableFuture.runAsync(() -> {
            try {
                // 1) 发送 start（含用户信息）
                String startData = String.format(
                        "{\"conversationId\":\"%s\",\"user\":{\"id\":\"%s\",\"username\":\"%s\",\"department\":\"%s\",\"role\":\"%s\"}}",
                        finalConvId,
                        profile.getOrDefault("id", ""),
                        profile.getOrDefault("username", ""),
                        profile.getOrDefault("department", ""),
                        profile.getOrDefault("role", "")
                );
                emitter.send(SseEmitter.event().name("start").data(startData));

                // 2) 流式调用 AI
                StringBuilder fullReply = new StringBuilder();

                chatClient.prompt()
                        .messages(historyMessages)
                        .user(request.getMessage())
                        .stream()
                        .content()
                        .doOnNext(chunk -> {
                            try {
                                emitter.send(SseEmitter.event().name("chunk").data(chunk));
                                fullReply.append(chunk);
                            } catch (IOException e) {
                                throw new RuntimeException("SSE 发送失败", e);
                            }
                        })
                        .doOnComplete(() -> {
                            conversationStore.append(finalConvId, "assistant", fullReply.toString());
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("done")
                                        .data("{\"conversationId\":\"" + finalConvId + "\"}"));
                                emitter.complete();
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                            log.info("[AI Stream] done, convId={}, replyLength={}", finalConvId, fullReply.length());
                        })
                        .doOnError(error -> {
                            log.error("[AI Stream] error, convId={}: {}", finalConvId, error.getMessage());
                            try {
                                emitter.send(SseEmitter.event().name("error").data(error.getMessage()));
                            } catch (IOException ignored) {}
                            emitter.completeWithError(error);
                        })
                        .blockLast();

            } catch (Exception e) {
                log.error("[AI Stream] 异常, convId={}: {}", finalConvId, e.getMessage());
                try { emitter.send(SseEmitter.event().name("error").data(e.getMessage())); } catch (IOException ignored) {}
                emitter.completeWithError(e);
            }
        });

        emitter.onCompletion(() -> log.debug("[AI Stream] SSE completed, convId={}", finalConvId));
        emitter.onTimeout(() -> log.warn("[AI Stream] SSE timeout, convId={}", finalConvId));

        return emitter;
    }

    // ======================== 会话管理 ========================

    @GetMapping("/conversations/{conversationId}")
    public Result<List<Map<String, String>>> loadConversation(@PathVariable String conversationId) {
        return Result.ok(conversationStore.load(conversationId));
    }

    @DeleteMapping("/conversations/{conversationId}")
    public Result<Void> deleteConversation(@PathVariable String conversationId) {
        conversationStore.delete(conversationId);
        return Result.ok();
    }
}
