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
import com.asset.service.asset.AssetImportService;
import com.asset.util.AssetImportSchema;
import com.asset.vo.asset.AssetImportPreviewVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class ImportCreatePreviewTool implements AiTool {
    private static final int MAX_HEADERS = 50;
    private static final int MAX_ROWS = 500;

    private final AssetImportService importService;
    private final AiDataSanitizer sanitizer;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("batchId", AiToolSchemas.integer("普通导入预览批次 ID"));
        outputProperties.put("batchNo", AiToolSchemas.string("普通导入预览批次号"));
        outputProperties.put("status", AiToolSchemas.string("预览批次状态"));
        outputProperties.put("totalRows", AiToolSchemas.integer("总行数"));
        outputProperties.put("validRows", AiToolSchemas.integer("有效行数"));
        outputProperties.put("errorRows", AiToolSchemas.integer("错误行数"));
        outputProperties.put("expireTime", AiToolSchemas.string("预览过期时间"));
        outputProperties.put("rows", AiToolSchemas.array("普通导入确定性校验后的前 100 行预览"));
        outputProperties.put("appliedMappings", AiToolSchemas.any("实际采用的原始列到标准字段映射"));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());
        return new AiToolMetadata(
            "import.createPreview",
            "根据人工选择的列映射创建普通导入预览批次；只写预览草稿，不确认导入、不写资产主表",
            AiToolSchemas.object(Map.of(
                "fileName", AiToolSchemas.string("预览文件名"),
                "headers", AiToolSchemas.array("原始表头，最多 50 列", AiToolSchemas.string("原始列名")),
                "rows", AiToolSchemas.array("按原始表头组织的数据行，最多 500 行"),
                "columnMapping", AiToolSchemas.any("原始列名到标准字段的映射对象")
            ), List.of("fileName", "headers", "rows", "columnMapping")),
            AiToolSchemas.object(outputProperties, List.of(
                "batchId", "batchNo", "status", "totalRows", "validRows", "errorRows", "rows",
                "appliedMappings", "evidence", "confidence", "requiresHumanAction"
            )),
            "asset:asset:import",
            ToolRiskLevel.DRAFT,
            AiToolSideEffect.PLAN_ONLY,
            true,
            20,
            AiToolIdempotencyPolicy.RUN_SCOPED_DRAFT,
            Set.of(),
            true
        );
    }

    @Override
    public Object execute(Map<String, Object> input) {
        String fileName = requiredText(input, "fileName");
        List<String> headers = requiredHeaders(input);
        Map<String, String> columnMapping = requiredMapping(input, headers);
        List<Map<String, Object>> sourceRows = requiredRows(input);
        List<Map<String, Object>> canonicalRows = transform(sourceRows, columnMapping);

        AssetImportPreviewVO preview = importService.createPreviewDraft(fileName, canonicalRows);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", preview.getBatchId());
        result.put("batchNo", preview.getBatchNo());
        result.put("status", preview.getStatus());
        result.put("totalRows", preview.getTotalRows());
        result.put("validRows", preview.getValidRows());
        result.put("errorRows", preview.getErrorRows());
        result.put("expireTime", preview.getExpireTime() == null ? null : preview.getExpireTime().toString());
        result.put("rows", preview.getRows() == null ? List.of() : preview.getRows());
        result.put("appliedMappings", Collections.unmodifiableMap(new LinkedHashMap<>(columnMapping)));
        return decisionSupport(preview, columnMapping.size()).enrich(result);
    }

    private AiDecisionSupport decisionSupport(AssetImportPreviewVO preview, int mappingCount) {
        List<AiEvidence> evidence = new ArrayList<>();
        evidence.add(new AiEvidence(
            "DRAFT_CREATE", "asset_import_batch", String.valueOf(preview.getBatchId()), "IMPORT_PREVIEW_CREATED",
            "已使用 " + mappingCount + " 个列映射创建普通导入预览批次 " + preview.getBatchNo(),
            "当前只生成预览草稿，尚未写入资产主表"
        ));
        evidence.add(new AiEvidence(
            "DETERMINISTIC_CHECK", "asset_import_batch", String.valueOf(preview.getBatchId()), "IMPORT_PREVIEW_VALIDATION",
            "普通导入规则校验总行数 " + preview.getTotalRows() + "，有效 " + preview.getValidRows() + "，错误 " + preview.getErrorRows(),
            preview.getErrorRows() != null && preview.getErrorRows() > 0
                ? "存在错误行，需要人工修复或确认仅导入有效行" : "当前预览行均通过确定性校验"
        ));

        boolean hasErrors = preview.getErrorRows() != null && preview.getErrorRows() > 0;
        List<String> risks = hasErrors
            ? List.of("预览中存在错误行；若直接确认，普通导入只会写入有效行并形成部分成功结果") : List.of();
        List<String> warnings = new ArrayList<>();
        warnings.add("AI 仅应用列重命名映射，不会自动修改分类值或其他源数据");
        if (preview.getTotalRows() != null && preview.getTotalRows() > 100) {
            warnings.add("返回结果只展示前 100 行，完整错误请使用现有错误报告接口查看");
        }
        warnings.add("预览批次默认保留 7 天，过期后不能确认");
        int confidence = hasErrors ? (preview.getValidRows() != null && preview.getValidRows() > 0 ? 75 : 40) : 95;
        return new AiDecisionSupport(
            evidence,
            confidence,
            risks,
            warnings,
            true,
            List.of(
                "人工核对列映射、有效行和错误行",
                "需要修复时修改源数据并重新创建预览",
                "确认无误后通过现有导入确认接口并提供 Idempotency-Key"
            )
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

    private Map<String, String> requiredMapping(Map<String, Object> input, List<String> headers) {
        if (input == null || !(input.get("columnMapping") instanceof Map<?, ?> values) || values.isEmpty()) {
            throw new BusinessException("columnMapping 不能为空");
        }
        Set<String> available = Set.copyOf(headers);
        Set<String> targets = new HashSet<>();
        Map<String, String> mapping = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : values.entrySet()) {
            String source = entry.getKey() == null ? "" : String.valueOf(entry.getKey()).trim();
            String target = entry.getValue() == null ? "" : String.valueOf(entry.getValue()).trim();
            if (!available.contains(source)) throw new BusinessException("columnMapping 包含未知原始列：" + safe(source));
            if (!AssetImportSchema.supported(target)) throw new BusinessException("不支持的标准字段：" + target);
            if (!targets.add(target)) throw new BusinessException("多个原始列不能映射到同一标准字段：" + target);
            mapping.put(source, target);
        }
        List<String> missing = AssetImportSchema.requiredHeaders().stream().filter(field -> !targets.contains(field)).sorted().toList();
        if (!missing.isEmpty()) throw new BusinessException("缺少必填字段映射：" + String.join(", ", missing));
        return Collections.unmodifiableMap(mapping);
    }

    private List<Map<String, Object>> requiredRows(Map<String, Object> input) {
        if (input == null || !(input.get("rows") instanceof List<?> values) || values.isEmpty()) {
            throw new BusinessException("rows 不能为空");
        }
        if (values.size() > MAX_ROWS) throw new BusinessException("rows 最多支持 " + MAX_ROWS + " 行");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object value : values) {
            if (!(value instanceof Map<?, ?> source)) throw new BusinessException("rows 中每一项必须为对象");
            Map<String, Object> row = new LinkedHashMap<>();
            source.forEach((key, item) -> row.put(String.valueOf(key), item));
            rows.add(Collections.unmodifiableMap(row));
        }
        return List.copyOf(rows);
    }

    private List<Map<String, Object>> transform(List<Map<String, Object>> sourceRows, Map<String, String> mapping) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> sourceRow : sourceRows) {
            Map<String, Object> targetRow = new LinkedHashMap<>();
            mapping.forEach((source, target) -> targetRow.put(target, sourceRow.get(source)));
            rows.add(Collections.unmodifiableMap(targetRow));
        }
        return List.copyOf(rows);
    }

    private String safe(String value) {
        String sanitized = sanitizer.sanitizeText(value);
        if (sanitized == null || sanitized.length() <= 200) return sanitized;
        return sanitized.substring(0, 200);
    }
    private String requiredText(Map<String, Object> input, String field) {
        String value = input == null || input.get(field) == null ? null : String.valueOf(input.get(field)).trim();
        if (!StringUtils.hasText(value)) throw new BusinessException(field + " 不能为空");
        if (value.length() > 255) throw new BusinessException(field + " 长度不能超过 255");
        return value;
    }
}