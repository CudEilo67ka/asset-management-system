package com.asset.ai.model;

import com.asset.config.AiProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "asset.ai.provider", havingValue = "deepseek")
public class DeepSeekAiModelGateway implements AiModelGateway {
    private final AiProperties properties;

    @Override
    public AiModelResponse complete(List<AiPromptMessage> messages) {
        if (!properties.isEnabled() || !StringUtils.hasText(properties.getApiKey())) {
            throw failure(503, "AI_MODEL_NOT_CONFIGURED", "AI 配置未完成");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("messages", messages.stream().map(item -> Map.of("role", item.role(), "content", item.content())).toList());
        body.put("max_tokens", properties.getMaxOutputTokens());
        body.put("stream", false);
        try {
            Duration timeout = Duration.ofSeconds(Math.max(1, properties.getTimeoutSeconds()));
            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(timeout);
            requestFactory.setReadTimeout(timeout);
            Map<?, ?> response = RestClient.builder().baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory).build().post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                .body(body).retrieve().body(Map.class);
            return parseResponse(response);
        } catch (AiModelException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 429) {
                throw failure(429, "AI_MODEL_RATE_LIMITED", "模型服务请求过于频繁，请稍后重试");
            }
            if (status >= 500) {
                throw failure(503, "AI_MODEL_UPSTREAM_ERROR", "模型服务暂时不可用");
            }
            throw failure(503, "AI_MODEL_REQUEST_REJECTED", "模型服务拒绝了请求");
        } catch (ResourceAccessException ex) {
            if (isTimeout(ex)) {
                throw failure(503, "AI_MODEL_TIMEOUT", "模型服务响应超时");
            }
            throw failure(503, "AI_MODEL_UNAVAILABLE", "模型服务暂时不可用");
        } catch (RestClientException ex) {
            if (isTimeout(ex)) {
                throw failure(503, "AI_MODEL_TIMEOUT", "模型服务响应超时");
            }
            if (hasCause(ex, JsonProcessingException.class) || hasCause(ex, HttpMessageConversionException.class)) {
                throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
            }
            throw failure(503, "AI_MODEL_UNAVAILABLE", "模型服务暂时不可用");
        } catch (Exception ex) {
            throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
        }
    }

    @Override
    public String modelName() {
        return properties.getModel();
    }

    private AiModelResponse parseResponse(Map<?, ?> response) {
        if (response == null) {
            throw failure(503, "AI_MODEL_EMPTY_RESPONSE", "模型服务返回了空响应");
        }
        Object choicesValue = response.get("choices");
        if (choicesValue == null) {
            throw failure(503, "AI_MODEL_EMPTY_RESPONSE", "模型服务返回了空响应");
        }
        if (!(choicesValue instanceof List<?> choices)) {
            throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
        }
        if (choices.isEmpty()) {
            throw failure(503, "AI_MODEL_EMPTY_RESPONSE", "模型服务返回了空响应");
        }
        if (!(choices.get(0) instanceof Map<?, ?> choice) || !(choice.get("message") instanceof Map<?, ?> message)) {
            throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
        }
        Object contentValue = message.get("content");
        if (contentValue != null && !(contentValue instanceof String)) {
            throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
        }
        String content = contentValue instanceof String value ? value : "";
        if (!StringUtils.hasText(content)) {
            throw failure(503, "AI_MODEL_EMPTY_RESPONSE", "模型服务返回了空响应");
        }

        Integer inputTokens = null;
        Integer outputTokens = null;
        Object usageValue = response.get("usage");
        if (usageValue != null) {
            if (!(usageValue instanceof Map<?, ?> usage)) {
                throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
            }
            inputTokens = number(usage.get("prompt_tokens"));
            outputTokens = number(usage.get("completion_tokens"));
        }
        return new AiModelResponse(content, inputTokens, outputTokens);
    }

    private Integer number(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.intValue();
        throw failure(503, "AI_MODEL_MALFORMED_RESPONSE", "模型服务返回了无法解析的响应");
    }

    private boolean isTimeout(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SocketTimeoutException || current instanceof HttpTimeoutException) return true;
            String message = current.getMessage();
            if (message != null) {
                String normalized = message.toLowerCase(java.util.Locale.ROOT);
                if (normalized.contains("timed out") || normalized.contains("timeout")) return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean hasCause(Throwable throwable, Class<? extends Throwable> type) {
        Throwable current = throwable;
        while (current != null) {
            if (type.isInstance(current)) return true;
            current = current.getCause();
        }
        return false;
    }

    private AiModelException failure(int status, String type, String message) {
        return new AiModelException(status, type, message);
    }
}