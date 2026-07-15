package com.asset.ai.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "asset.ai.provider", havingValue = "fake")
public class FakeAiModelGateway implements AiModelGateway {
    private static final Pattern NUMBER = Pattern.compile("(\\d+)");
    private final ObjectMapper objectMapper;

    @Override
    public AiModelResponse complete(List<AiPromptMessage> messages) {
        String context = messages.isEmpty() ? "" : messages.get(messages.size() - 1).content();
        if (context.contains("只输出 JSON 对象")) {
            return new AiModelResponse(intent(context), 0, 0);
        }
        return new AiModelResponse("测试模型已根据受控业务数据生成结果：" + limit(context, 500), 0, 0);
    }

    @Override
    public String modelName() {
        return "fake-ai";
    }

    private String intent(String prompt) {
        String message = prompt;
        int start = prompt.indexOf("用户消息：");
        int end = prompt.indexOf("\n只输出", start);
        if (start >= 0) {
            message = prompt.substring(start + 5, end > start ? end : prompt.length()).trim();
        }
        Matcher matcher = NUMBER.matcher(message);
        String id = matcher.find() ? matcher.group(1) : null;
        Map<String, Object> input = new LinkedHashMap<>();
        String tool;
        if ((message.contains("评估") || message.contains("风险")) && id != null) {
            tool = "apply.evaluate";
            input.put("applyId", Long.valueOf(id));
        } else if (message.contains("维修历史") && id != null) {
            tool = "repair.getHistory";
            input.put("assetId", Long.valueOf(id));
        } else if ((message.contains("审批") || message.contains("申领建议")) && id != null) {
            tool = "apply.createApprovalDraft";
            input.put("applyId", Long.valueOf(id));
        } else if (message.contains("可分配")) {
            tool = "asset.findAssignable";
            if (id != null) input.put("categoryId", Long.valueOf(id));
        } else if (message.contains("详情") && id != null) {
            tool = "asset.getDetail";
            input.put("assetId", Long.valueOf(id));
        } else {
            tool = "asset.search";
            input.put("keyword", message);
            input.put("pageSize", 20);
        }
        try {
            return objectMapper.writeValueAsString(Map.of("tool", tool, "input", input));
        } catch (Exception ex) {
            return "";
        }
    }

    private String limit(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
