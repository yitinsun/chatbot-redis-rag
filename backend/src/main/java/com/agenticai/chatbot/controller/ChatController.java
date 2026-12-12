package com.agenticai.chatbot.controller;

import com.agenticai.chatbot.service.IngestionService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient chatClient;
    private final IngestionService ingestionService;

    public ChatController(ChatClient chatClient, IngestionService ingestionService) {
        this.chatClient = chatClient;
        this.ingestionService = ingestionService;
    }

    public record ChatRequest(String message) {}

    public record ChatResponse(String reply, String timestamp) {}

    public record IngestRequest(String title, String content) {}

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String aiResponse = chatClient.prompt()
                .user(request.message())
                .call()
                .content();

        return ResponseEntity.ok(new ChatResponse(aiResponse, Instant.now().toString()));
    }

    @PostMapping("/documents/ingest")
    public ResponseEntity<Map<String, Object>> ingest(@RequestBody IngestRequest request) {
        if (request.content() == null || request.content().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Content is required"));
        }

        String source = (request.title() == null || request.title().isBlank())
                ? "user-note-" + Instant.now().toEpochMilli()
                : request.title();

        int chunksStored = ingestionService.ingestText(request.content(), source);
        return ResponseEntity.ok(Map.of(
                "status", "indexed",
                "source", source,
                "chunks", chunksStored
        ));
    }
}
