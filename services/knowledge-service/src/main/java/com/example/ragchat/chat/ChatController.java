package com.example.ragchat.chat;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ChatService.AnswerResponse chat(@Valid @RequestBody ChatRequest request) {
        return chatService.ask(request.question());
    }

    public record ChatRequest(@NotBlank @Size(max = 2000) String question) {
    }
}
