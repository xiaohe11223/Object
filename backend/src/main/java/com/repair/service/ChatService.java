package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.repair.entity.ChatMessage;
import com.repair.exception.BusinessException;
import com.repair.mapper.ChatMessageMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ChatService {

    private static final int MAX_MESSAGE_LENGTH = 2000;
    private static final int HISTORY_LIMIT = 20;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private ChatCacheService chatCacheService;

    @Value("${openai.api-key:}")
    private String apiKey;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    @Value("${openai.model:gpt-4o-mini}")
    private String model;

    @Value("${openai.timeout:60000}")
    private long timeout;

    @Value("${openai.fallback-enabled:true}")
    private boolean fallbackEnabled;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private static final String SYSTEM_PROMPT =
            "你是一位专业的汽车维修助手，服务于汽车维修门店管理系统。你的职责是：\n" +
            "1. 回答汽车故障诊断、维修方案、保养周期等技术问题\n" +
            "2. 解释配件更换建议、维修工时估算\n" +
            "3. 提供日常用车保养建议\n" +
            "4. 用通俗易懂的中文回答，必要时使用专业术语\n" +
            "请直接给出有帮助的回答，不要重复用户的问题。";

    public SseEmitter streamChat(Integer userId, String userMessage) {
        String trimmed = userMessage == null ? "" : userMessage.trim();
        if (trimmed.isEmpty()) {
            throw new BusinessException("消息内容不能为空");
        }
        if (trimmed.length() > MAX_MESSAGE_LENGTH) {
            throw new BusinessException("消息长度不能超过" + MAX_MESSAGE_LENGTH + "字");
        }

        SseEmitter emitter = new SseEmitter(120_000L);

        ChatMessage userMsg = new ChatMessage();
        userMsg.setUserId(userId);
        userMsg.setRole("user");
        userMsg.setContent(trimmed);
        userMsg.setCreatedAt(LocalDateTime.now());
        chatMessageMapper.insert(userMsg);
        chatCacheService.evictHistory(userId);

        List<ChatMessage> history = getRecentMessages(userId, HISTORY_LIMIT);

        executor.execute(() -> {
            try {
                if (isApiConfigured()) {
                    streamFromOpenAi(userId, history, emitter);
                } else if (fallbackEnabled) {
                    streamFallbackReply(userId, trimmed, emitter);
                } else {
                    sendError(emitter, "请先在 application.yml 中配置 openai.api-key");
                }
            } catch (Exception e) {
                if (fallbackEnabled) {
                    try {
                        streamFallbackReply(userId, trimmed, emitter);
                    } catch (Exception fallbackError) {
                        sendError(emitter, "AI 服务暂时不可用：" + e.getMessage());
                    }
                } else {
                    sendError(emitter, "AI 服务暂时不可用：" + e.getMessage());
                }
            }
        });

        return emitter;
    }

    private boolean isApiConfigured() {
        return apiKey != null && !apiKey.isBlank() && !apiKey.startsWith("sk-your-api-key");
    }

    private void streamFromOpenAi(Integer userId, List<ChatMessage> history, SseEmitter emitter) throws Exception {
        ArrayNode messagesArray = objectMapper.createArrayNode();

        ObjectNode systemMsg = objectMapper.createObjectNode();
        systemMsg.put("role", "system");
        systemMsg.put("content", SYSTEM_PROMPT);
        messagesArray.add(systemMsg);

        for (ChatMessage msg : history) {
            ObjectNode m = objectMapper.createObjectNode();
            m.put("role", msg.getRole());
            m.put("content", msg.getContent());
            messagesArray.add(m);
        }

        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.set("messages", messagesArray);
        requestBody.put("stream", true);
        requestBody.put("temperature", 0.7);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofMillis(timeout))
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                .build();

        HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

        if (response.statusCode() != 200) {
            String errorBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
            throw new BusinessException(parseApiError(errorBody));
        }

        StringBuilder fullResponse = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring(5).trim();
                if (data.isEmpty() || "[DONE]".equals(data)) {
                    continue;
                }

                JsonNode chunk = objectMapper.readTree(data);
                JsonNode choices = chunk.path("choices");
                if (!choices.isArray() || choices.isEmpty()) {
                    continue;
                }

                String content = choices.get(0).path("delta").path("content").asText("");
                if (!content.isEmpty()) {
                    fullResponse.append(content);
                    sendChunk(emitter, content);
                }
            }
        }

        if (fullResponse.isEmpty()) {
            throw new BusinessException("AI 未返回有效内容");
        }

        saveAssistantMessage(userId, fullResponse.toString());
        sendDone(emitter);
    }

    private void streamFallbackReply(Integer userId, String userMessage, SseEmitter emitter) throws Exception {
        String reply = LocalKnowledgeBase.answer(userMessage);
        int chunkSize = 8;
        for (int i = 0; i < reply.length(); i += chunkSize) {
            String chunk = reply.substring(i, Math.min(i + chunkSize, reply.length()));
            sendChunk(emitter, chunk);
            Thread.sleep(30);
        }
        saveAssistantMessage(userId, reply);
        sendDone(emitter);
    }

    private void saveAssistantMessage(Integer userId, String content) {
        ChatMessage assistantMsg = new ChatMessage();
        assistantMsg.setUserId(userId);
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(content);
        assistantMsg.setCreatedAt(LocalDateTime.now());
        chatMessageMapper.insert(assistantMsg);
        chatCacheService.evictHistory(userId);
    }

    private void sendChunk(SseEmitter emitter, String content) throws Exception {
        ObjectNode event = objectMapper.createObjectNode();
        event.put("type", "chunk");
        event.put("content", content);
        emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(event)));
    }

    private void sendDone(SseEmitter emitter) throws Exception {
        ObjectNode doneEvent = objectMapper.createObjectNode();
        doneEvent.put("type", "done");
        emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(doneEvent)));
        emitter.complete();
    }

    private void sendError(SseEmitter emitter, String message) {
        try {
            ObjectNode errorEvent = objectMapper.createObjectNode();
            errorEvent.put("type", "error");
            errorEvent.put("content", message);
            emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(errorEvent)));
            emitter.complete();
        } catch (Exception ignored) {
            emitter.completeWithError(new RuntimeException(message));
        }
    }

    private String parseApiError(String errorBody) {
        try {
            JsonNode root = objectMapper.readTree(errorBody);
            JsonNode message = root.path("error").path("message");
            if (!message.isMissingNode()) {
                return message.asText();
            }
        } catch (Exception ignored) {
            // ignore parse errors
        }
        return errorBody.length() > 200 ? errorBody.substring(0, 200) : errorBody;
    }

    public List<ChatMessage> getRecentMessages(Integer userId, int limit) {
        List<ChatMessage> cached = chatCacheService.getHistory(userId, limit);
        if (cached != null) {
            return cached;
        }

        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMessage::getUserId, userId)
                .orderByDesc(ChatMessage::getCreatedAt)
                .last("LIMIT " + limit);
        List<ChatMessage> messages = chatMessageMapper.selectList(wrapper);
        java.util.Collections.reverse(messages);
        chatCacheService.setHistory(userId, messages);
        return messages;
    }

    public void clearHistory(Integer userId) {
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMessage::getUserId, userId);
        chatMessageMapper.delete(wrapper);
        chatCacheService.evictHistory(userId);
    }
}
