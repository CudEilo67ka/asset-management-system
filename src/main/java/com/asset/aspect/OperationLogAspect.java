package com.asset.aspect;

import com.asset.annotation.OperationLog;
import com.asset.entity.sys.SysLogOperation;
import com.asset.security.LoginUser;
import com.asset.service.sys.SysLogOperationService;
import com.asset.util.SecurityUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {
    private static final Set<String> SENSITIVE_KEYS = Set.of("password", "oldpassword", "newpassword", "token",
        "accesstoken", "refreshtoken", "authorization", "secret", "apikey", "phone", "mobile");
    private static final int MAX_USERNAME_LENGTH = 20;
    private static final int MAX_OPERATION_LENGTH = 50;
    private static final int MAX_MODULE_LENGTH = 50;
    private static final int MAX_TARGET_LENGTH = 100;
    private static final int MAX_URL_LENGTH = 200;
    private static final int MAX_IP_LENGTH = 50;
    private static final int MAX_ERROR_LENGTH = 500;
    private static final int MAX_TEXT_LENGTH = 2000;

    private final SysLogOperationService sysLogOperationService;
    private final ObjectMapper objectMapper;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable ex) {
            error = ex;
            throw ex;
        } finally {
            saveLog(joinPoint, operationLog, result, error, System.currentTimeMillis() - start);
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, OperationLog operationLog, Object result, Throwable error, long executionTime) {
        try {
            HttpServletRequest request = currentRequest();
            SysLogOperation log = new SysLogOperation();
            fillUser(log);
            log.setOperation(limit(operationLog.operation(), MAX_OPERATION_LENGTH));
            log.setModule(limit(operationLog.module(), MAX_MODULE_LENGTH));
            log.setTarget(limit(operationLog.target(), MAX_TARGET_LENGTH));
            log.setTargetId(resolveTargetId(joinPoint, operationLog));
            log.setRequestMethod(request == null ? null : limit(request.getMethod(), 10));
            log.setRequestUrl(request == null ? null : limit(request.getRequestURI(), MAX_URL_LENGTH));
            log.setRequestParams(limit(serializeParams(joinPoint, request), MAX_TEXT_LENGTH));
            log.setResponseResult(limit(serialize(result), MAX_TEXT_LENGTH));
            log.setIpAddress(limit(clientIp(request), MAX_IP_LENGTH));
            log.setExecutionTime((int) Math.min(executionTime, Integer.MAX_VALUE));
            log.setStatus(error == null ? 1 : 0);
            log.setErrorMsg(error == null ? null : limit(sanitizeText(error.getMessage()), MAX_ERROR_LENGTH));
            sysLogOperationService.save(log);
        } catch (Exception ignored) {
            // 操作日志记录失败不影响业务流程。
        }
    }

    private void fillUser(SysLogOperation log) {
        try {
            LoginUser user = SecurityUtils.currentLoginUser();
            log.setUserId(user.getUserId());
            log.setUsername(limit(user.getUsername(), MAX_USERNAME_LENGTH));
        } catch (Exception ex) {
            log.setUsername("anonymous");
        }
    }

    private String serializeParams(ProceedingJoinPoint joinPoint, HttpServletRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (request != null && !request.getParameterMap().isEmpty()) {
            params.put("query", request.getParameterMap());
        }
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] names = signature.getParameterNames();
        Object[] values = joinPoint.getArgs();
        Map<String, Object> body = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (skipParam(value)) {
                continue;
            }
            body.put(names != null && i < names.length ? names[i] : "arg" + i, value);
        }
        if (!body.isEmpty()) {
            params.put("args", body);
        }
        return params.isEmpty() ? null : serialize(params);
    }

    private boolean skipParam(Object value) {
        return value == null
            || value instanceof HttpServletRequest
            || value instanceof jakarta.servlet.http.HttpServletResponse
            || value instanceof MultipartFile
            || value instanceof MultipartFile[];
    }

    private String serialize(Object value) {
        if (value == null) {
            return null;
        }
        try {
            JsonNode node = objectMapper.valueToTree(value);
            redact(node);
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            return sanitizeText(String.valueOf(value));
        }
    }

    private Long resolveTargetId(ProceedingJoinPoint joinPoint, OperationLog operationLog) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] names = signature.getParameterNames();
        Object[] values = joinPoint.getArgs();
        for (int i = 0; names != null && i < names.length; i++) {
            String name = names[i];
            boolean matchesConfigured = StringUtils.hasText(operationLog.targetIdParam()) && operationLog.targetIdParam().equals(name);
            boolean matchesDefault = !StringUtils.hasText(operationLog.targetIdParam())
                && ("id".equals(name) || name.endsWith("Id"));
            if ((matchesConfigured || matchesDefault) && values[i] instanceof Number number) {
                return number.longValue();
            }
        }
        return null;
    }

    private void redact(JsonNode node) {
        if (node == null) return;
        if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            java.util.List<String> names = new java.util.ArrayList<>();
            object.fieldNames().forEachRemaining(names::add);
            for (String name : names) {
                JsonNode child = object.get(name);
                String normalizedName = name.toLowerCase().replace("_", "").replace("-", "");
                if (SENSITIVE_KEYS.contains(normalizedName)) {
                    object.put(name, "***");
                } else if (child != null && child.isTextual()) {
                    object.put(name, sanitizeText(child.asText()));
                } else {
                    redact(child);
                }
            }
        } else if (node.isArray()) {
            ArrayNode array = (ArrayNode) node;
            for (int index = 0; index < array.size(); index++) {
                JsonNode child = array.get(index);
                if (child.isTextual()) {
                    array.set(index, objectMapper.getNodeFactory().textNode(sanitizeText(child.asText())));
                } else {
                    redact(child);
                }
            }
        }
    }

    private String sanitizeText(String value) {
        if (value == null) return null;
        return value
            .replaceAll("(?i)Bearer\\s+[A-Za-z0-9._\\-]+", "Bearer ***")
            .replaceAll("(?i)(api[_-]?key|token|password|secret)\\s*[:=]\\s*\\S+", "$1=***")
            .replaceAll("(?<!\\d)1[3-9]\\d{9}(?!\\d)", "***PHONE***");
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return StringUtils.hasText(realIp) ? realIp : request.getRemoteAddr();
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
