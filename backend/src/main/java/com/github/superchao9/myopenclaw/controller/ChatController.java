package com.github.superchao9.myopenclaw.controller;

import com.github.superchao9.myopenclaw.agent.OpenClawClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Chat Controller
 * Handles chat requests with OpenClaw
 *
 * @author superchao9
 * @version 1.0.0
 * @since 2026-03-05
 */

@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    private final OpenClawClient openClawClient;

    /**
     * Send chat message (SSE streaming response)
     */
    @GetMapping(value = "/api/v1/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@RequestParam String message) {
        log.info("Chat message: {}", message);

        // Simulate streaming response
        String[] responses = {
                "Received your request: " + message,
                "Analyzing requirements...",
                "Based on your description, I will generate the following code structure:",
                "1. SQL table schema design",
                "2. Java backend Controller",
                "3. Vue3 frontend page",
                "Generation complete!"
        };

        return Flux.fromArray(responses)
                .delayElements(Duration.ofMillis(300))
                .map(msg -> "data: " + msg + "\n\n");
    }

    /**
     * Send chat message via POST - call OpenClaw
     */
    @PostMapping("/api/v1/chat")
    public Map<String, Object> sendChat(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        log.info("Chat request: {}", message);

        String response;
        int code = 200;
        String msg = "success";

        // Check if OpenClaw is available
        if (openClawClient.isAvailable()) {
            // Call OpenClaw for chat
            response = openClawClient.chatSync(message);

            // Handle rate limit error
            if (response != null && response.startsWith("[RATE_LIMIT]")) {
                code = 429;  // HTTP 429 Too Many Requests
                msg = "rate_limit";
            }
        } else {
            // OpenClaw not available, use local smart response
            log.warn("OpenClaw not available, using fallback response");
            response = generateSmartResponse(message);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("data", Map.of(
                "message", message,
                "response", response
        ));
        result.put("msg", msg);
        return result;
    }

    /**
     * Generate smart response based on user input
     */
    private String generateSmartResponse(String message) {
        String lowerMsg = message.toLowerCase();

        // Database related
        if (lowerMsg.contains("table") || lowerMsg.contains("database") || lowerMsg.contains("sql") || lowerMsg.contains("field")) {
            return "I understand you need to design a database table schema. Please tell me:\n" +
                   "1. What is the table name?\n" +
                   "2. What fields are needed (name and type)?\n" +
                   "3. Do you need to relate to other tables?\n\n" +
                   "Example: \"Create a user table with username, email, and phone fields\"";
        }

        // Java backend related
        if (lowerMsg.contains("java") || lowerMsg.contains("backend") || lowerMsg.contains("api") ||
            lowerMsg.contains("controller") || lowerMsg.contains("interface")) {
            return "I can help you generate Java backend code. Please describe:\n" +
                   "1. Entity/Resource name\n" +
                   "2. Required interfaces (CRUD, etc.)\n" +
                   "3. Special business logic\n\n" +
                   "Example: \"Generate order management CRUD interfaces with order number, amount, and status fields\"";
        }

        // Frontend related
        if (lowerMsg.contains("vue") || lowerMsg.contains("frontend") || lowerMsg.contains("page") ||
            lowerMsg.contains("component") || lowerMsg.contains("ui")) {
            return "I can generate Vue3 frontend code. Please tell me:\n" +
                   "1. Page/Component name\n" +
                   "2. Required features (forms, tables, etc.)\n" +
                   "3. Data fields\n\n" +
                   "Example: \"Generate a user list page with search and pagination\"";
        }

        // Generate/Create related
        if (lowerMsg.contains("generate") || lowerMsg.contains("create") || lowerMsg.contains("new")) {
            return "Okay, I'll help you generate code. Please describe your requirements in more detail, including:\n" +
                   "- Technology type (SQL/Java/Vue)\n" +
                   "- Feature requirements\n" +
                   "- Field/Parameter descriptions";
        }

        // Greetings
        if (lowerMsg.contains("hello") || lowerMsg.contains("hi")) {
            return "Hello! I'm the FJC Code Generation Assistant. I can help you:\n" +
                   "• Generate database table schemas (SQL)\n" +
                   "• Generate Java backend code\n" +
                   "• Generate Vue3 frontend pages\n\n" +
                   "Please describe your requirements, for example: \"Create a user management module\"";
        }

        // Default response
        return "Received your message: \"" + message + "\"\n\n" +
               "I can help you generate the following types of code:\n" +
               "1. **Database Table Schema** - Say \"Create XXX table\"\n" +
               "2. **Java Backend Code** - Say \"Generate XXX interface\"\n" +
               "3. **Vue Frontend Page** - Say \"Generate XXX page\"\n\n" +
               "Please describe your requirements in more detail.";
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/api/v1/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        boolean available = openClawClient.isAvailable();
        result.put("code", available ? 200 : 503);
        result.put("data", Map.of("status", available ? "UP" : "DOWN"));
        result.put("msg", available ? "success" : "OpenClaw not available");
        return result;
    }
}
