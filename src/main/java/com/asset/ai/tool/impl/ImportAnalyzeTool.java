package com.asset.ai.tool.impl;

import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiDecisionSupport;
import com.asset.ai.tool.AiEvidence;
import com.asset.ai.tool.AiTool;
import com.asset.ai.tool.AiToolIdempotencyPolicy;
import com.asset.ai.tool.AiToolMetadata;
import com.asset.ai.tool.AiToolSchemas;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.entity.asset.AssetCategory;
import com.asset.service.asset.AssetCategoryService;
import com.asset.util.AssetImportSchema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class ImportAnalyzeTool implements AiTool {
    private static final int MAX_HEADERS = 50;
    private static final int MAX_SAMPLE_ROWS = 20;
    private static final int MAX_ISSUES = 50;

    private final AssetCategoryService categoryService;
    private final AiDataSanitizer sanitizer;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("mappingStatus", AiToolSchemas.string("READY 或 NEEDS_REVIEW"));
        outputProperties.put("columnMappings", AiToolSchemas.array("列映射建议"));
        outputProperties.put("missingRequiredFields", AiToolSchemas.array("尚未映射的必填标准字段"));
        outputProperties.put("sampleIssueCount", AiToolSchemas.integer("样例数据问题数"));
        outputProperties.put("sampleIssues", AiToolSchemas.array("样例格式和分类问题"));
        outputProperties.put("categorySuggestions", AiToolSchemas.array("分类匹配建议"));
        outputProperties.put("supportedFields", AiToolSchemas.array("普通导入支持的标准字段"));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());
        return new AiToolMetadata(
            "import.analyze",
            "分析待导入表头和少量样例行，生成列映射、分类匹配和错误解释；不创建批次、不修改原始数据",
            AiToolSchemas.object(Map.of(
                "headers", AiToolSchemas.array("原始表头，最多 50 列", AiToolSchemas.string("原始列名")),
                "sampleRows", AiToolSchemas.array("按原始表头组织的样例行，最多 20 行")
            ), List.of("headers")),
            AiToolSchemas.object(outputProperties, List.of(
                "mappingStatus", "columnMappings", "missingRequiredFields", "sampleIssueCount",
                "sampleIssues", "categorySuggestions", "supportedFields", "evidence", "confidence", "requiresHumanAction"
            )),
            "asset:asset:import",
            ToolRiskLevel.ANALYZE,
            AiToolSideEffect.NONE,
            false,
            10,
            AiToolIdempotencyPolicy.READ_ONLY,
            Set.of(),
            true
        );
    }

    @Override
    public Object execute(Map<String, Object> input) {
        List<String> headers = requiredHeaders(input);
        List<Map<String, Object>> sampleRows = optionalRows(input, "sampleRows", MAX_SAMPLE_ROWS);
        List<AssetCategory> categories = categoryService.list().stream()
            .filter(category -> category.getStatus() == null || category.getStatus() == 1)
            .toList();

        List<HeaderMapping> mappings = headers.stream().map(this::mapping).toList();
        Set<String> mappedTargets = new HashSet<>();
        Set<String> duplicateTargets = new HashSet<>();
        for (HeaderMapping mapping : mappings) {
            if (mapping.targetField() != null && !mappedTargets.add(mapping.targetField())) {
                duplicateTargets.add(mapping.targetField());
            }
        }
        List<String> missingRequired = AssetImportSchema.requiredHeaders().stream()
            .filter(field -> !mappedTargets.contains(field)).sorted().toList();

        Map<String, String> sourceByTarget = new LinkedHashMap<>();
        for (HeaderMapping mapping : mappings) {
            if (mapping.targetField() != null && !duplicateTargets.contains(mapping.targetField())) {
                sourceByTarget.putIfAbsent(mapping.targetField(), mapping.sourceHeader());
            }
        }

        List<Map<String, Object>> issues = new ArrayList<>();
        List<Map<String, Object>> categorySuggestions = new ArrayList<>();
        Set<String> sampleCodes = new HashSet<>();
        for (int index = 0; index < sampleRows.size(); index++) {
            analyzeRow(index + 1, sampleRows.get(index), sourceByTarget, categories, sampleCodes,
                issues, categorySuggestions);
        }

        long unmappedCount = mappings.stream().filter(item -> item.targetField() == null).count();
        boolean hasSuggestedMappings = mappings.stream().anyMatch(item -> "SUGGESTED".equals(item.matchType()));
        boolean ready = missingRequired.isEmpty() && duplicateTargets.isEmpty();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mappingStatus", ready ? "READY" : "NEEDS_REVIEW");
        result.put("columnMappings", mappings.stream().map(HeaderMapping::toMap).toList());
        result.put("missingRequiredFields", missingRequired);
        result.put("sampleIssueCount", issues.size());
        result.put("sampleIssues", List.copyOf(issues));
        result.put("categorySuggestions", List.copyOf(categorySuggestions));
        result.put("supportedFields", AssetImportSchema.headers());
        return decisionSupport(headers.size(), sampleRows.size(), categories.size(), missingRequired, duplicateTargets,
            issues.size(), unmappedCount, hasSuggestedMappings, !categorySuggestions.isEmpty()).enrich(result);
    }

    private HeaderMapping mapping(String sourceHeader) {
        String exact = AssetImportSchema.exactTarget(sourceHeader);
        if (exact != null) return new HeaderMapping(safe(sourceHeader), exact, "EXACT", 100);
        String suggested = AssetImportSchema.suggestedTarget(sourceHeader);
        if (suggested != null) return new HeaderMapping(safe(sourceHeader), suggested, "SUGGESTED", 80);
        return new HeaderMapping(safe(sourceHeader), null, "UNMAPPED", 0);
    }

    private void analyzeRow(int rowNo, Map<String, Object> row, Map<String, String> sourceByTarget,
                            List<AssetCategory> categories, Set<String> sampleCodes,
                            List<Map<String, Object>> issues, List<Map<String, Object>> categorySuggestions) {
        required(rowNo, row, sourceByTarget, "assetName", "资产名称不能为空", issues);
        required(rowNo, row, sourceByTarget, "categoryCode", "资产分类不能为空", issues);
        format(rowNo, row, sourceByTarget, "unitPrice", "DECIMAL_FORMAT", "单价必须为数字", issues, this::decimal);
        format(rowNo, row, sourceByTarget, "usefulLife", "INTEGER_FORMAT", "使用年限必须为整数", issues, this::integer);
        format(rowNo, row, sourceByTarget, "purchaseDate", "DATE_FORMAT", "购置日期必须为 yyyy-MM-dd", issues, this::date);
        format(rowNo, row, sourceByTarget, "warrantyEnd", "DATE_FORMAT", "保修截止日期必须为 yyyy-MM-dd", issues, this::date);

        String code = mappedText(row, sourceByTarget, "assetCode");
        if (StringUtils.hasText(code) && !sampleCodes.add(code)) {
            addIssue(issues, rowNo, "assetCode", "SAMPLE_DUPLICATE", "样例行内资产编码重复");
        }

        String categoryValue = mappedText(row, sourceByTarget, "categoryCode");
        if (!StringUtils.hasText(categoryValue)) return;
        List<AssetCategory> exact = categories.stream().filter(category -> categoryEquals(category, categoryValue)).toList();
        if (!exact.isEmpty()) return;
        List<AssetCategory> fuzzy = categories.stream().filter(category -> categorySimilar(category, categoryValue)).limit(3).toList();
        if (fuzzy.size() == 1) {
            AssetCategory category = fuzzy.get(0);
            Map<String, Object> suggestion = new LinkedHashMap<>();
            suggestion.put("rowNo", rowNo);
            suggestion.put("sourceValue", safe(categoryValue));
            suggestion.put("suggestedCategoryCode", safe(category.getCategoryCode()));
            suggestion.put("suggestedCategoryName", safe(category.getCategoryName()));
            suggestion.put("matchType", "FUZZY");
            categorySuggestions.add(java.util.Collections.unmodifiableMap(suggestion));
        } else if (fuzzy.isEmpty()) {
            addIssue(issues, rowNo, "categoryCode", "CATEGORY_NOT_FOUND", "未找到可匹配的启用资产分类");
        } else {
            addIssue(issues, rowNo, "categoryCode", "CATEGORY_AMBIGUOUS", "存在多个相似分类，需要人工选择");
        }
    }

    private AiDecisionSupport decisionSupport(int headerCount, int sampleCount, int categoryCount,
                                              List<String> missingRequired, Set<String> duplicateTargets,
                                              int issueCount, long unmappedCount, boolean hasSuggestedMappings,
                                              boolean hasCategorySuggestions) {
        List<AiEvidence> evidence = new ArrayList<>();
        evidence.add(new AiEvidence(
            "SCHEMA_CHECK", "import_draft", "headers", "IMPORT_HEADER_MAPPING",
            "已分析 " + headerCount + " 个表头，普通导入支持 " + AssetImportSchema.headers().size() + " 个标准字段",
            missingRequired.isEmpty() ? "必填列已获得映射建议" : "仍有必填列未映射"
        ));
        evidence.add(new AiEvidence(
            "SAMPLE_CHECK", "import_draft", "sample_rows", "IMPORT_SAMPLE_VALIDATION",
            "已检查 " + sampleCount + " 行样例，发现 " + issueCount + " 个格式或分类问题",
            "完整数据仍需进入普通导入预览执行确定性校验"
        ));
        evidence.add(new AiEvidence(
            "REFERENCE_CHECK", "asset_category", "enabled", "IMPORT_CATEGORY_REFERENCE",
            "分类建议基于当前可用的 " + categoryCount + " 个启用分类",
            "分类建议仅供人工选择，不会覆盖原始值"
        ));

        List<String> risks = new ArrayList<>();
        if (!missingRequired.isEmpty()) risks.add("必填字段尚未完成映射：" + String.join(", ", missingRequired));
        if (!duplicateTargets.isEmpty()) risks.add("多个原始列映射到同一标准字段：" + String.join(", ", duplicateTargets));
        if (issueCount > 0) risks.add("样例数据存在格式、重复或分类问题，直接创建预览会产生错误行");
        List<String> warnings = new ArrayList<>();
        if (unmappedCount > 0) warnings.add("有 " + unmappedCount + " 个原始列未映射，创建预览时将被忽略");
        if (hasSuggestedMappings) warnings.add("模糊列映射必须由人工确认后才能用于创建预览");
        if (hasCategorySuggestions) warnings.add("分类匹配建议不会自动修改源数据");
        warnings.add("当前格式检查只覆盖最多 " + MAX_SAMPLE_ROWS + " 行样例，完整校验以普通导入预览结果为准");

        int confidence;
        if (!missingRequired.isEmpty()) confidence = 45;
        else if (!duplicateTargets.isEmpty()) confidence = 55;
        else if (issueCount > 0) confidence = 75;
        else if (hasSuggestedMappings || hasCategorySuggestions) confidence = 85;
        else confidence = 95;
        return new AiDecisionSupport(
            evidence,
            confidence,
            risks,
            warnings,
            true,
            List.of("人工确认列映射和分类建议", "修复源数据后再调用 import.createPreview", "最终导入前检查普通预览错误行")
        );
    }

    private List<String> requiredHeaders(Map<String, Object> input) {
        if (input == null || !(input.get("headers") instanceof List<?> values) || values.isEmpty()) {
            throw new BusinessException("headers 不能为空");
        }
        if (values.size() > MAX_HEADERS) throw new BusinessException("headers 最多支持 " + MAX_HEADERS + " 列");
        List<String> headers = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        for (Object value : values) {
            String header = value == null ? "" : String.valueOf(value).trim();
            if (!StringUtils.hasText(header)) throw new BusinessException("表头不能为空");
            if (!unique.add(header)) throw new BusinessException("表头不能重复：" + safe(header));
            if (!header.equals(safe(header))) throw new BusinessException("表头不能包含敏感信息");
            headers.add(header);
        }
        return List.copyOf(headers);
    }

    private List<Map<String, Object>> optionalRows(Map<String, Object> input, String field, int max) {
        if (input == null || input.get(field) == null) return List.of();
        if (!(input.get(field) instanceof List<?> values)) throw new BusinessException(field + " 必须为数组");
        if (values.size() > max) throw new BusinessException(field + " 最多支持 " + max + " 行");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object value : values) {
            if (!(value instanceof Map<?, ?> source)) throw new BusinessException(field + " 中每一项必须为对象");
            Map<String, Object> row = new LinkedHashMap<>();
            source.forEach((key, item) -> row.put(String.valueOf(key), item));
            rows.add(java.util.Collections.unmodifiableMap(row));
        }
        return List.copyOf(rows);
    }

    private void required(int rowNo, Map<String, Object> row, Map<String, String> sourceByTarget,
                          String field, String message, List<Map<String, Object>> issues) {
        if (!StringUtils.hasText(mappedText(row, sourceByTarget, field))) {
            addIssue(issues, rowNo, field, "REQUIRED_VALUE_MISSING", message);
        }
    }

    private void format(int rowNo, Map<String, Object> row, Map<String, String> sourceByTarget,
                        String field, String code, String message, List<Map<String, Object>> issues,
                        ValueParser parser) {
        String value = mappedText(row, sourceByTarget, field);
        if (!StringUtils.hasText(value)) return;
        try {
            parser.parse(value);
        } catch (RuntimeException ex) {
            addIssue(issues, rowNo, field, code, message);
        }
    }

    private String mappedText(Map<String, Object> row, Map<String, String> sourceByTarget, String target) {
        String source = sourceByTarget.get(target);
        if (source == null) return null;
        Object value = row.get(source);
        return value == null ? null : String.valueOf(value).trim();
    }

    private void addIssue(List<Map<String, Object>> issues, int rowNo, String field, String code, String message) {
        if (issues.size() >= MAX_ISSUES) return;
        Map<String, Object> issue = new LinkedHashMap<>();
        issue.put("rowNo", rowNo);
        issue.put("field", field);
        issue.put("code", code);
        issue.put("message", safe(message));
        issues.add(Map.copyOf(issue));
    }

    private boolean categoryEquals(AssetCategory category, String value) {
        return equalsIgnoreCase(category.getCategoryCode(), value) || equalsIgnoreCase(category.getCategoryName(), value);
    }

    private boolean categorySimilar(AssetCategory category, String value) {
        String source = normalized(value);
        String code = normalized(category.getCategoryCode());
        String name = normalized(category.getCategoryName());
        boolean codeMatches = !code.isEmpty() && (code.contains(source) || source.contains(code));
        boolean nameMatches = !name.isEmpty() && (name.contains(source) || source.contains(name));
        return source.length() >= 2 && (codeMatches || nameMatches);
    }

    private boolean equalsIgnoreCase(String first, String second) {
        return first != null && second != null && first.trim().equalsIgnoreCase(second.trim());
    }

    private String normalized(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-]", "");
    }

    private String safe(String value) {
        String sanitized = sanitizer.sanitizeText(value);
        if (sanitized == null || sanitized.length() <= 200) return sanitized;
        return sanitized.substring(0, 200);
    }

    private void decimal(String value) {
        new BigDecimal(value);
    }

    private void integer(String value) {
        Integer.parseInt(value);
    }

    private void date(String value) {
        LocalDate.parse(value);
    }

    private interface ValueParser {
        void parse(String value);
    }

    private record HeaderMapping(String sourceHeader, String targetField, String matchType, int confidence) {
        Map<String, Object> toMap() {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("sourceHeader", sourceHeader);
            value.put("targetField", targetField);
            value.put("matchType", matchType);
            value.put("confidence", confidence);
            return java.util.Collections.unmodifiableMap(value);
        }
    }
}