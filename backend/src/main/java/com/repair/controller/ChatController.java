package com.repair.controller;

import com.repair.common.Result;
import com.repair.dto.ChatRequest;
import com.repair.entity.ChatMessage;
import com.repair.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @PostMapping(value = "/send", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sendMessage(@Valid @RequestBody ChatRequest request,
                                  @RequestAttribute Integer userId) {
        return chatService.streamChat(userId, request.getMessage());
    }

    @GetMapping("/history")
    public Result<List<ChatMessage>> getHistory(@RequestAttribute Integer userId) {
        List<ChatMessage> messages = chatService.getRecentMessages(userId, 50);
        return Result.success(messages);
    }

    @DeleteMapping("/history")
    public Result<Void> clearHistory(@RequestAttribute Integer userId) {
        chatService.clearHistory(userId);
        return Result.success("对话记录已清空", null);
    }
}
