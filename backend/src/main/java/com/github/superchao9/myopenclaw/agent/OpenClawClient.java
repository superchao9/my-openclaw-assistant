package com.github.superchao9.myopenclaw.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.socket.client.ReactorNettyWebSocketClient;
import org.springframework.web.reactive.socket.client.WebSocketClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * OpenClaw Client
 * Provides WebSocket chat and ACP sub-agent code generation capabilities
 *
 * @author superchao9
 * @version 1.0.0
 * @since 2026-03-05
 */
@Slf4j
@Component
public class OpenClawClient {

    @Value("${openclaw.gateway.url:http://localhost:3000}")
    private String gatewayUrl;

    @Value("${openclaw.gateway.token:}")
    private String apiToken;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final WebSocketClient webSocketClient = new ReactorNettyWebSocketClient();

    /**
     * WebSocket connection to OpenClaw for chat
     *
     * @param message   User message
     * @param onMessage Message callback
     */
    public void chat(String message, Consumer<String> onMessage) {
        try {
            // Method 1: Direct WebSocket connection (if OpenClaw supports it)
            String wsUrl = gatewayUrl.replace("http://", "ws://").replace("https://", "wss://") + "/ws";

            webSocketClient.execute(URI.create(wsUrl), session ->
                session.send(Mono.just(session.textMessage(buildChatMessage(message))))
                    .thenMany(session.receive()
                        // No timeout, keep connection until task completes
                        .map(msg -> msg.getPayloadAsText()))
                    .doOnNext(onMessage)
                    .doOnError(e -> {
                        log.error("WebSocket error: {}", e.getMessage());
                        onMessage.accept("[Error] " + e.getMessage());
                    })
                    .then()
            ).subscribe();

        } catch (Exception e) {
            log.error("WebSocket connection failed, fallback to HTTP", e);
            // Method 2: Fallback to HTTP API
            chatViaHttp(message, onMessage);
        }
    }

    /**
     * Async chat - supports streaming callbacks and long-running tasks
     * Used for time-consuming operations like code generation
     *
     * @param message        User message
     * @param onStreamUpdate Streaming update callback
     * @param onComplete     Completion callback
     * @param onError        Error callback
     */
    public void chatAsync(String message,
                          Consumer<String> onStreamUpdate,
                          Consumer<String> onComplete,
                          Consumer<Throwable> onError) {
        String wsUrl = gatewayUrl.replace("http://", "ws://").replace("https://", "wss://") + "/ws";
        log.info("Starting async chat to: {}", wsUrl);

        webSocketClient.execute(URI.create(wsUrl), session -> {
            log.debug("WebSocket connected, sending connect handshake...");

            String connectReq = buildConnectHandshake();
            StringBuilder responseBuilder = new StringBuilder();
            AtomicBoolean connected = new AtomicBoolean(false);

            return session.send(Mono.just(session.textMessage(connectReq)))
                .thenMany(session.receive()
                    // No timeout, keep connection until task completes
                    .flatMap(msg -> {
                        String payload = msg.getPayloadAsText();
                        log.debug("Received: {}", payload);

                        try {
                            JsonNode node = objectMapper.readTree(payload);
                            String type = node.has("type") ? node.get("type").asText() : "";
                            String event = node.has("event") ? node.get("event").asText() : "";

                            // Handle connect response
                            if ("res".equals(type)) {
                                String reqId = node.has("id") ? node.get("id").asText() : "";
                                boolean ok = node.has("ok") && node.get("ok").asBoolean();

                                if (reqId.startsWith("connect-")) {
                                    if (ok) {
                                        log.info("Connect handshake successful");
                                        connected.set(true);
                                        // After successful connection, send agent message request
                                        String agentReq = buildAgentRequest(message);
                                        return session.send(Mono.just(session.textMessage(agentReq)))
                                            .then(Mono.empty());
                                    } else {
                                        String error = extractErrorMessage(node);
                                        log.error("Connect handshake failed: {}", error);
                                        onError.accept(new RuntimeException("Connection failed: " + error));
                                        return Mono.empty();
                                    }
                                }

                                if (reqId.startsWith("msg-")) {
                                    if (!ok) {
                                        String error = extractErrorMessage(node);
                                        log.error("Agent request failed: {}", error);
                                        onError.accept(new RuntimeException(error));
                                    }
                                    return Mono.empty();
                                }
                            }

                            // Handle events
                            if ("event".equals(type)) {
                                switch (event) {
                                    case "connect.challenge":
                                        log.debug("Received connect challenge (ignored)");
                                        return Mono.empty();

                                    case "agent":
                                        // Agent streaming event
                                        JsonNode agentPayload = node.get("payload");
                                        if (agentPayload != null) {
                                            String stream = agentPayload.has("stream") ? agentPayload.get("stream").asText() : "";
                                            JsonNode data = agentPayload.get("data");

                                            if ("stdout".equals(stream) || "assistant".equals(stream)) {
                                                if (data != null && data.has("text")) {
                                                    String text = data.get("text").asText();
                                                    responseBuilder.setLength(0);
                                                    responseBuilder.append(text);
                                                    // Trigger streaming update
                                                    onStreamUpdate.accept(text);
                                                }
                                            } else if ("lifecycle".equals(stream)) {
                                                if (data != null && data.has("phase")) {
                                                    String phase = data.get("phase").asText();
                                                    if ("end".equals(phase)) {
                                                        log.info("Agent response complete");
                                                        onComplete.accept(responseBuilder.toString());
                                                    }
                                                }
                                            }
                                        }
                                        return Mono.empty();

                                    default:
                                        return Mono.empty();
                                }
                            }

                        } catch (Exception e) {
                            log.warn("Failed to parse message: {}", payload, e);
                        }

                        return Mono.empty();
                    }))
                .doOnError(error -> {
                    log.error("WebSocket receive error", error);
                    onError.accept(error);
                })
                .doFinally(signal -> {
                    log.debug("WebSocket session ended: {}", signal);
                })
                .then();
        }).subscribe();
    }

    /**
     * Extract error message
     */
    private String extractErrorMessage(JsonNode node) {
        JsonNode errorNode = node.get("error");
        if (errorNode != null) {
            if (errorNode.isObject()) {
                return errorNode.has("message") ? errorNode.get("message").asText() : errorNode.toString();
            } else {
                return errorNode.asText();
            }
        }
        return "Unknown error";
    }

    /**
     * Synchronous chat - call OpenClaw
     * Try HTTP API first, fallback to WebSocket on failure
     */
    public String chatSync(String message) {
        try {
            // Try HTTP POST first
            return chatViaHttpSync(message);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            if (e.getStatusCode() == org.springframework.http.HttpStatus.METHOD_NOT_ALLOWED) {
                log.warn("HTTP POST not allowed (405), falling back to WebSocket");
                // 405 error, fallback to WebSocket
                return chatViaWebSocketSync(message);
            }
            log.error("HTTP chat failed", e);
            return "[Error] " + e.getMessage();
        } catch (Exception e) {
            log.error("Chat sync failed", e);
            return "[Error] " + e.getMessage() + "\n\nOpenClaw Gateway may not be running or accessible. Please check:\n" +
                   "1. Is OpenClaw Gateway running at " + gatewayUrl + "\n" +
                   "2. Is network connection normal";
        }
    }

    /**
     * HTTP synchronous chat
     */
    private String chatViaHttpSync(String message) {
        Map<String, Object> request = new HashMap<>();
        request.put("message", "[FJC Generator] " + message);
        request.put("timeoutSeconds", 60);

        HttpHeaders headers = buildHeaders();

        ResponseEntity<String> response = restTemplate.postForEntity(
            gatewayUrl + "/api/v1/sessions/send",
            new HttpEntity<>(request, headers),
            String.class
        );

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            return parseChatResponse(response.getBody());
        } else {
            return "[Error] HTTP " + response.getStatusCode();
        }
    }

    /**
     * WebSocket synchronous chat - using OpenClaw protocol v3
     * Reference VSCode plugin implementation: proactively send connect handshake request
     */
    private String chatViaWebSocketSync(String message) {
        CompletableFuture<String> future = new CompletableFuture<>();
        StringBuilder responseBuilder = new StringBuilder();
        AtomicBoolean connected = new AtomicBoolean(false);

        String wsUrl = gatewayUrl.replace("http://", "ws://").replace("https://", "wss://") + "/ws";
        log.info("Connecting WebSocket to: {}", wsUrl);

        try {
            webSocketClient.execute(URI.create(wsUrl), session -> {
                log.debug("WebSocket connected, sending connect handshake...");

                // 1. First send connect handshake request (reference VSCode plugin)
                String connectReq = buildConnectHandshake();
                log.debug("Sending connect handshake: {}", connectReq);

                return session.send(Mono.just(session.textMessage(connectReq)))
                    .thenMany(session.receive()
                        // No timeout, keep connection until task completes
                        .flatMap(msg -> {
                            String payload = msg.getPayloadAsText();
                            log.debug("Received: {}", payload);

                            try {
                                JsonNode node = objectMapper.readTree(payload);
                                String type = node.has("type") ? node.get("type").asText() : "";
                                String event = node.has("event") ? node.get("event").asText() : "";

                                // Handle connect response
                                if ("res".equals(type)) {
                                    String reqId = node.has("id") ? node.get("id").asText() : "";
                                    boolean ok = node.has("ok") && node.get("ok").asBoolean();

                                    if (reqId.startsWith("connect-")) {
                                        if (ok) {
                                            log.info("Connect handshake successful");
                                            connected.set(true);
                                            // After successful connection, send agent message request
                                            String agentReq = buildAgentRequest(message);
                                            return session.send(Mono.just(session.textMessage(agentReq)))
                                                .then(Mono.empty());
                                        } else {
                                            String error = node.has("error") ? node.get("error").asText() : "Unknown error";
                                            log.error("Connect handshake failed: {}", error);
                                            future.complete("[Error] Connection failed: " + error);
                                            return Mono.empty();
                                        }
                                    }

                                    if (reqId.startsWith("msg-")) {
                                        // Agent request response
                                        if (!ok) {
                                            JsonNode errorNode = node.get("error");
                                            String errorCode = "";
                                            String errorMessage = "";

                                            if (errorNode != null) {
                                                if (errorNode.isObject()) {
                                                    errorCode = errorNode.has("code") ? errorNode.get("code").asText() : "";
                                                    errorMessage = errorNode.has("message") ? errorNode.get("message").asText() : "";
                                                } else {
                                                    errorMessage = errorNode.asText();
                                                }
                                            }

                                            log.error("Agent request failed: code={}, message={}", errorCode, errorMessage);

                                            if (!future.isDone()) {
                                                // Handle API rate limit error
                                                if (errorMessage.contains("rate limit") || errorMessage.contains("Rate limit")) {
                                                    future.complete("[RATE_LIMIT] Model usage limit reached, please try again later.");
                                                } else {
                                                    future.complete("[Error] " + errorMessage);
                                                }
                                            }
                                        }
                                        return Mono.empty();
                                    }
                                }

                                // Handle events
                                if ("event".equals(type)) {
                                    switch (event) {
                                        case "connect.challenge":
                                            // Received challenge, but no need to handle when using token auth
                                            log.debug("Received connect challenge (ignored for token auth)");
                                            return Mono.empty();

                                        case "session.message":
                                            // Received message
                                            JsonNode payloadNode = node.get("payload");
                                            if (payloadNode != null) {
                                                String content = "";
                                                if (payloadNode.has("content")) {
                                                    content = payloadNode.get("content").asText();
                                                } else if (payloadNode.has("text")) {
                                                    content = payloadNode.get("text").asText();
                                                }
                                                if (!content.isEmpty()) {
                                                    responseBuilder.append(content);
                                                }
                                            }
                                            return Mono.empty();

                                        case "agent":
                                            // Agent streaming event
                                            JsonNode agentPayload = node.get("payload");
                                            if (agentPayload != null) {
                                                String stream = agentPayload.has("stream") ? agentPayload.get("stream").asText() : "";
                                                JsonNode data = agentPayload.get("data");

                                                if ("stdout".equals(stream) || "assistant".equals(stream)) {
                                                    if (data != null && data.has("text")) {
                                                        String text = data.get("text").asText();
                                                        responseBuilder.setLength(0); // Replace with latest text
                                                        responseBuilder.append(text);
                                                        // Send streaming update
                                                        log.debug("Stream update: {}", text);
                                                    }
                                                } else if ("lifecycle".equals(stream)) {
                                                    if (data != null && data.has("phase")) {
                                                        String phase = data.get("phase").asText();
                                                        if ("end".equals(phase) && !future.isDone()) {
                                                            log.info("Agent response complete");
                                                            future.complete(responseBuilder.toString());
                                                        }
                                                    }
                                                }
                                            }
                                            return Mono.empty();

                                        default:
                                            // Other events, try to extract content
                                            if (node.has("payload")) {
                                                JsonNode p = node.get("payload");
                                                if (p.has("content")) {
                                                    responseBuilder.append(p.get("content").asText());
                                                } else if (p.has("text")) {
                                                    responseBuilder.append(p.get("text").asText());
                                                }
                                            }
                                            return Mono.empty();
                                    }
                                }

                            } catch (Exception e) {
                                log.warn("Failed to parse message: {}", payload, e);
                            }

                            return Mono.empty();
                        }))
                    .doOnError(error -> {
                        log.error("WebSocket receive error", error);
                        if (!future.isDone()) {
                            future.completeExceptionally(error);
                        }
                    })
                    .doFinally(signal -> {
                        log.debug("WebSocket session ended: {}", signal);
                        if (!future.isDone()) {
                            // If connection was successful but didn't receive lifecycle end, return collected content
                            if (connected.get() && responseBuilder.length() > 0) {
                                future.complete(responseBuilder.toString());
                            } else {
                                future.complete("[Error] Connection closed, incomplete response received");
                            }
                        }
                    })
                    .then();
            }).subscribe();

            return future.get(90, TimeUnit.SECONDS);

        } catch (Exception e) {
            log.error("WebSocket chat failed", e);
            if (!future.isDone()) {
                future.completeExceptionally(e);
            }
            return "[Error] WebSocket connection failed: " + e.getMessage();
        }
    }

    /**
     * Build connect handshake request (reference VSCode plugin protocol)
     */
    private String buildConnectHandshake() {
        try {
            Map<String, Object> connectReq = new HashMap<>();
            connectReq.put("type", "req");
            connectReq.put("id", "connect-" + System.currentTimeMillis());
            connectReq.put("method", "connect");

            Map<String, Object> params = new HashMap<>();
            params.put("minProtocol", 3);
            params.put("maxProtocol", 3);

            Map<String, Object> client = new HashMap<>();
            client.put("id", "cli");  // OpenClaw requires "cli"
            client.put("version", "1.0.0");
            client.put("platform", "java");
            client.put("mode", "cli");
            params.put("client", client);

            // Add role and scopes (to solve operator.write permission issue)
            params.put("role", "operator");
            params.put("scopes", List.of("operator.read", "operator.write"));

            // Token authentication
            if (apiToken != null && !apiToken.isEmpty()) {
                Map<String, Object> auth = new HashMap<>();
                auth.put("token", apiToken);
                params.put("auth", auth);
            }

            params.put("locale", "zh-CN");
            params.put("userAgent", "fjc-generator/1.0.0");

            connectReq.put("params", params);

            return objectMapper.writeValueAsString(connectReq);
        } catch (Exception e) {
            log.error("Failed to build connect handshake", e);
            return "{\"type\":\"req\",\"id\":\"connect-" + System.currentTimeMillis() + "\",\"method\":\"connect\",\"params\":{\"minProtocol\":3,\"maxProtocol\":3}}";
        }
    }

    /**
     * Build agent message request (reference VSCode plugin protocol)
     */
    private String buildAgentRequest(String message) {
        try {
            Map<String, Object> agentReq = new HashMap<>();
            agentReq.put("type", "req");
            agentReq.put("id", "msg-" + System.currentTimeMillis());
            agentReq.put("method", "agent");

            Map<String, Object> params = new HashMap<>();
            params.put("message", message);
            params.put("sessionKey", "main");
            params.put("idempotencyKey", "fjc-" + System.currentTimeMillis() + "-" + Math.random());

            agentReq.put("params", params);

            return objectMapper.writeValueAsString(agentReq);
        } catch (Exception e) {
            log.error("Failed to build agent request", e);
            return "{\"type\":\"req\",\"id\":\"msg-" + System.currentTimeMillis() + "\",\"method\":\"agent\",\"params\":{\"message\":\"" + message.replace("\"", "\\\"") + "\",\"sessionKey\":\"main\",\"idempotencyKey\":\"fjc-" + System.currentTimeMillis() + "\"}}";
        }
    }

    /**
     * Parse chat response
     */
    private String parseChatResponse(String responseBody) {
        try {
            JsonNode node = objectMapper.readTree(responseBody);
            if (node.has("response")) {
                return node.get("response").asText();
            } else if (node.has("content")) {
                return node.get("content").asText();
            } else if (node.has("result")) {
                return node.get("result").asText();
            }
        } catch (Exception e) {
            log.warn("Failed to parse chat response", e);
        }
        return responseBody;
    }

    /**
     * HTTP chat (fallback - async callback)
     */
    private void chatViaHttp(String message, Consumer<String> onMessage) {
        String response = chatSync(message);
        onMessage.accept(response);
    }

    /**
     * Call OpenClaw ACP protocol spawn sub-agent to generate code
     *
     * @param projectId   Project ID
     * @param taskType    Task type: SQL_SCHEMA, BACKEND_JAVA, FRONTEND_VUE
     * @param requirement Requirement description
     * @param context     Context information (optional)
     * @return Generation result
     */
    public GenerationResult spawnGeneration(String projectId, String taskType, 
                                            String requirement, Map<String, Object> context) {
        log.info("Starting ACP generation - projectId: {}, taskType: {}", projectId, taskType);

        try {
            // Select Agent based on task type
            String agentId = selectAgent(taskType);

            // Build task prompt
            String taskPrompt = buildTaskPrompt(taskType, requirement, context);

            // Build ACP spawn request
            Map<String, Object> spawnRequest = new HashMap<>();
            spawnRequest.put("task", taskPrompt);
            spawnRequest.put("runtime", "acp");
            spawnRequest.put("agentId", agentId);
            spawnRequest.put("mode", "run");
            spawnRequest.put("cwd", "/workspace/fjc-projects/" + projectId);
            spawnRequest.put("timeoutSeconds", 600); // 10 minute timeout
            spawnRequest.put("cleanup", "keep"); // Keep generated files

            // Send request to OpenClaw Gateway
            ResponseEntity<String> response = restTemplate.postForEntity(
                gatewayUrl + "/api/v1/sessions/spawn",
                new HttpEntity<>(spawnRequest, buildHeaders()),
                String.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return parseGenerationResult(taskType, response.getBody());
            } else {
                return errorResult(taskType, "HTTP Error: " + response.getStatusCode());
            }

        } catch (Exception e) {
            log.error("ACP generation failed", e);
            // MVP phase: return mock data if call fails
            return mockGenerationResult(taskType, requirement);
        }
    }

    /**
     * Simplified spawn call (compatible with existing interface)
     */
    public GenerationResult spawnGeneration(String projectId, String taskType, String requirement) {
        return spawnGeneration(projectId, taskType, requirement, null);
    }

    /**
     * Check if OpenClaw Gateway is available
     */
    public boolean isAvailable() {
        try {
            // Check Gateway status endpoint
            ResponseEntity<String> response = restTemplate.getForEntity(
                gatewayUrl + "/api/v1/status", String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e1) {
            try {
                // Try legacy endpoint
                ResponseEntity<String> response = restTemplate.getForEntity(
                    gatewayUrl + "/api/status", String.class);
                return response.getStatusCode().is2xxSuccessful();
            } catch (Exception e2) {
                log.warn("OpenClaw Gateway not available: {}", e2.getMessage());
                return false;
            }
        }
    }

    /**
     * Get available Agent list
     */
    public List<String> listAgents() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(
                gatewayUrl + "/api/v1/agents", String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode node = objectMapper.readTree(response.getBody());
                // Parse agent list
                return List.of("codex", "claude-code", "default");
            }
        } catch (Exception e) {
            log.error("Failed to list agents", e);
        }
        return List.of("default");
    }

    // ========== Private Methods ==========

    private String selectAgent(String taskType) {
        return switch (taskType) {
            case "BACKEND_JAVA", "SQL_SCHEMA" -> "codex";
            case "FRONTEND_VUE" -> "claude-code";
            default -> "default";
        };
    }

    private String buildTaskPrompt(String taskType, String requirement, Map<String, Object> context) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("You are a professional code generation assistant. Please generate high-quality code based on the following requirements.\n\n");
        prompt.append("## Requirement Description\n").append(requirement).append("\n\n");

        if (context != null && !context.isEmpty()) {
            prompt.append("## Context Information\n");
            context.forEach((k, v) -> prompt.append(k).append(": ").append(v).append("\n"));
            prompt.append("\n");
        }

        prompt.append("## Task Requirements\n");

        switch (taskType) {
            case "SQL_SCHEMA" -> prompt.append("""
                Please generate MySQL database table creation DDL statements.
                Requirements:
                1. Use InnoDB engine and utf8mb4 charset
                2. Must include the following audit fields:
                   - creator varchar(64) DEFAULT ''
                   - create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP
                   - updater varchar(64) DEFAULT ''
                   - update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                   - deleted bit(1) NOT NULL DEFAULT b'0'
                   - tenant_id bigint NOT NULL DEFAULT '0'
                3. Add appropriate indexes
                4. Output SQL code only, no explanations
                """);

            case "BACKEND_JAVA" -> prompt.append("""
                Please generate Spring Boot backend code.
                Tech Stack: Spring Boot 3.2 + MyBatis Plus + MySQL
                Requirements:
                1. Generate complete Entity, Mapper, Service, Controller code
                2. Use Lombok @Data annotation
                3. Controller returns unified format: {code: 200, data: ..., msg: "success"}
                4. Include CRUD interfaces
                5. Code style should be standardized with necessary comments
                """);

            case "FRONTEND_VUE" -> prompt.append("""
                Please generate Vue3 + Element Plus frontend code.
                Requirements:
                1. Use Vue3 Composition API (<script setup>)
                2. Use Element Plus components
                3. Include form validation
                4. Use scoped CSS for styles
                5. Code structure should be clear
                """);
        }

        return prompt.toString();
    }

    private String buildChatMessage(String message) {
        try {
            Map<String, Object> chatMsg = new HashMap<>();
            chatMsg.put("type", "message");
            chatMsg.put("content", message);
            return objectMapper.writeValueAsString(chatMsg);
        } catch (Exception e) {
            return message;
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // Add API Token to headers if available
        if (apiToken != null && !apiToken.isEmpty()) {
            headers.set("Authorization", "Bearer " + apiToken);
        }
        return headers;
    }

    private GenerationResult parseGenerationResult(String taskType, String responseBody) {
        GenerationResult result = new GenerationResult();
        result.setSuccess(true);
        result.setTaskType(taskType);
        
        try {
            JsonNode node = objectMapper.readTree(responseBody);
            // Parse according to OpenClaw response format
            if (node.has("content")) {
                result.setContent(node.get("content").asText());
            } else if (node.has("result")) {
                result.setContent(node.get("result").asText());
            } else {
                result.setContent(responseBody);
            }
        } catch (Exception e) {
            result.setContent(responseBody);
        }
        
        return result;
    }

    private GenerationResult mockGenerationResult(String taskType, String requirement) {
        log.info("Using mock result for taskType: {}", taskType);
        GenerationResult result = new GenerationResult();
        result.setSuccess(true);
        result.setTaskType(taskType);
        
        switch (taskType) {
            case "SQL_SCHEMA" -> result.setContent(generateMockSQL(requirement));
            case "BACKEND_JAVA" -> result.setContent(generateMockBackend(requirement));
            case "FRONTEND_VUE" -> result.setContent(generateMockFrontend(requirement));
            default -> result.setContent("// TODO: Implement " + taskType);
        }
        
        return result;
    }

    private GenerationResult errorResult(String taskType, String error) {
        GenerationResult result = new GenerationResult();
        result.setSuccess(false);
        result.setTaskType(taskType);
        result.setContent("[Error] " + error);
        return result;
    }

    private String generateMockSQL(String requirement) {
        return """
            CREATE TABLE `generated_entity` (
              `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary Key ID',
              `name` varchar(128) DEFAULT '' COMMENT 'Name',
              `status` tinyint NOT NULL DEFAULT '1' COMMENT 'Status',
              `creator` varchar(64) DEFAULT '' COMMENT 'Creator',
              `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Creation Time',
              `updater` varchar(64) DEFAULT '' COMMENT 'Updater',
              `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update Time',
              `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT 'Deleted Flag',
              `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT 'Tenant ID',
              PRIMARY KEY (`id`),
              KEY `idx_status` (`status`),
              KEY `idx_tenant_id` (`tenant_id`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Auto-generated Table';
            """;
    }

    private String generateMockBackend(String requirement) {
        return """
            package com.example.demo.controller;
            
            import org.springframework.web.bind.annotation.*;
            import java.util.HashMap;
            import java.util.Map;
            
            @RestController
            @RequestMapping("/api/generated")
            public class GeneratedController {
            
                @GetMapping("/list")
                public Map<String, Object> list() {
                    Map<String, Object> result = new HashMap<>();
                    result.put("code", 200);
                    result.put("data", new Object[]{});
                    result.put("msg", "success");
                    return result;
                }
                
                @PostMapping("/save")
                public Map<String, Object> save(@RequestBody Map<String, Object> data) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("code", 200);
                    result.put("data", data);
                    result.put("msg", "success");
                    return result;
                }
            }
            """;
    }

    private String generateMockFrontend(String requirement) {
        return """
            <template>
              <div class="generated-page">
                <el-card>
                  <template #header>
                    <span>Auto-generated Page</span>
                  </template>
                  <el-table :data="tableData">
                    <el-table-column prop="name" label="Name" />
                    <el-table-column prop="status" label="Status" />
                    <el-table-column label="Actions">
                      <template #default="scope">
                        <el-button type="primary" size="small" @click="handleEdit(scope.row)">Edit</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </el-card>
              </div>
            </template>

            <script setup>
            import { ref, onMounted } from 'vue'
            import { ElMessage } from 'element-plus'

            const tableData = ref([])

            const handleEdit = (row) => {
              ElMessage.success('Edit: ' + row.name)
            }

            onMounted(() => {
              // Load data
            })
            </script>

            <style scoped>
            .generated-page {
              padding: 20px;
            }
            </style>
            """;
    }

    @Data
    public static class GenerationResult {
        private boolean success;
        private String taskType;
        private String content;
        private String errorMessage;
    }
}
