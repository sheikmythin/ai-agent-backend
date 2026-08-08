package com.Introvert.ai_agent.controller;

import com.Introvert.ai_agent.service.GeminiService;
import com.Introvert.ai_agent.dto.ChatRequest;
import org.springframework.web.bind.annotation.*;
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final GeminiService geminiService;

    public ChatController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @PostMapping
    public String chat(@RequestBody ChatRequest request) {
        return geminiService.getResponse(request.getMessage());
    }
}