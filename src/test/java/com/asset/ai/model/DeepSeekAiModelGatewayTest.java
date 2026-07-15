package com.asset.ai.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.asset.config.AiProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeepSeekAiModelGatewayTest {
    private HttpServer server;
    private AiProperties properties;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        properties = new AiProperties();
        properties.setEnabled(true);
        properties.setApiKey("sk-test-secret");
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setTimeoutSeconds(2);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void should_parseContentAndUsage_when_responseIsValid() {
        respond(200, "{\"choices\":[{\"message\":{\"content\":\"ok\"}}],\"usage\":{\"prompt_tokens\":3,\"completion_tokens\":2}}");

        AiModelResponse response = gateway().complete(messages());

        assertThat(response.content()).isEqualTo("ok");
        assertThat(response.inputTokens()).isEqualTo(3);
        assertThat(response.outputTokens()).isEqualTo(2);
    }

    @Test
    void should_classify429WithoutLeakingProviderBody() {
        respond(429, "{\"error\":{\"message\":\"api_key=sk-provider-secret\"}}");

        assertFailure("AI_MODEL_RATE_LIMITED", "模型服务请求过于频繁，请稍后重试");
    }

    @Test
    void should_classify5xxAsUpstreamError() {
        respond(503, "{\"error\":{\"message\":\"internal stack and token=secret\"}}");

        assertFailure("AI_MODEL_UPSTREAM_ERROR", "模型服务暂时不可用");
    }

    @Test
    void should_classifyReadTimeout() {
        properties.setTimeoutSeconds(1);
        server.createContext("/chat/completions", exchange -> {
            try {
                Thread.sleep(1500L);
                send(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"late\"}}]}");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                exchange.close();
            }
        });

        assertFailure("AI_MODEL_TIMEOUT", "模型服务响应超时");
    }

    @Test
    void should_classifyEmptyAndMalformedResponses() {
        respond(200, "{\"choices\":[]}");
        assertFailure("AI_MODEL_EMPTY_RESPONSE", "模型服务返回了空响应");

        server.removeContext("/chat/completions");
        respond(200, "{not-json");
        assertFailure("AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
    }

    private void assertFailure(String type, String message) {
        assertThatThrownBy(() -> gateway().complete(messages()))
            .isInstanceOfSatisfying(AiModelException.class, ex -> {
                assertThat(ex.getFailureType()).isEqualTo(type);
                assertThat(ex.getMessage()).isEqualTo(message);
                assertThat(ex.getMessage()).doesNotContain("secret", "stack", "api_key");
            });
    }

    private DeepSeekAiModelGateway gateway() {
        return new DeepSeekAiModelGateway(properties);
    }

    private List<AiPromptMessage> messages() {
        return List.of(new AiPromptMessage("user", "hello"));
    }

    private void respond(int status, String body) {
        server.createContext("/chat/completions", exchange -> send(exchange, status, body));
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}