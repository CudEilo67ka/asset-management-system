package com.asset.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class AssetImportSchema {
    private static final List<String> HEADERS = List.of(
        "assetCode", "assetName", "categoryCode", "brand", "model", "unit", "unitPrice",
        "purchaseDate", "location", "warrantyEnd", "supplier", "usefulLife", "remark"
    );
    private static final Set<String> REQUIRED_HEADERS = Set.of("assetName", "categoryCode");
    private static final Map<String, String> ALIASES = aliases();
    private static final Map<String, String> SUGGESTION_ALIASES = suggestionAliases();

    private AssetImportSchema() {
    }

    public static List<String> headers() {
        return HEADERS;
    }

    public static Set<String> requiredHeaders() {
        return REQUIRED_HEADERS;
    }

    public static boolean supported(String field) {
        return HEADERS.contains(field);
    }

    public static String exactTarget(String sourceHeader) {
        if (sourceHeader == null) return null;
        String value = sourceHeader.trim();
        if (HEADERS.contains(value)) return value;
        return ALIASES.get(value);
    }

    public static String suggestedTarget(String sourceHeader) {
        String exact = exactTarget(sourceHeader);
        if (exact != null) return exact;
        String normalized = normalize(sourceHeader);
        if (normalized.isEmpty()) return null;
        String direct = SUGGESTION_ALIASES.get(normalized);
        if (direct != null) return direct;
        for (Map.Entry<String, String> entry : SUGGESTION_ALIASES.entrySet()) {
            if (normalized.contains(entry.getKey()) || entry.getKey().contains(normalized)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static Map<String, String> aliases() {
        Map<String, String> aliases = new LinkedHashMap<>();
        aliases.put("资产编码", "assetCode");
        aliases.put("资产名称", "assetName");
        aliases.put("分类编码", "categoryCode");
        aliases.put("资产分类", "categoryCode");
        aliases.put("品牌", "brand");
        aliases.put("型号", "model");
        aliases.put("单位", "unit");
        aliases.put("单价", "unitPrice");
        aliases.put("购置日期", "purchaseDate");
        aliases.put("存放位置", "location");
        aliases.put("保修截止日期", "warrantyEnd");
        aliases.put("供应商", "supplier");
        aliases.put("使用年限(月)", "usefulLife");
        aliases.put("备注", "remark");
        return Map.copyOf(aliases);
    }

    private static Map<String, String> suggestionAliases() {
        Map<String, String> aliases = new LinkedHashMap<>();
        addSuggestions(aliases, "assetCode", "资产编号", "设备编号", "设备编码", "编号", "code");
        addSuggestions(aliases, "assetName", "设备名称", "物品名称", "名称", "name");
        addSuggestions(aliases, "categoryCode", "设备分类", "分类名称", "资产类别", "类别", "category");
        addSuggestions(aliases, "brand", "品牌名称", "厂牌");
        addSuggestions(aliases, "model", "规格型号", "设备型号", "规格");
        addSuggestions(aliases, "unit", "计量单位");
        addSuggestions(aliases, "unitPrice", "价格", "金额", "采购单价", "采购价格", "price");
        addSuggestions(aliases, "purchaseDate", "采购日期", "购买日期", "入库日期", "date");
        addSuggestions(aliases, "location", "位置", "存放地点", "安装位置");
        addSuggestions(aliases, "warrantyEnd", "保修日期", "质保截止", "质保日期");
        addSuggestions(aliases, "supplier", "供应商名称", "供货商");
        addSuggestions(aliases, "usefulLife", "使用年限", "折旧年限", "寿命月数");
        addSuggestions(aliases, "remark", "说明", "补充说明", "comments");
        return Map.copyOf(aliases);
    }

    private static void addSuggestions(Map<String, String> aliases, String target, String... values) {
        for (String value : values) aliases.put(normalize(value), target);
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return value.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[\\s_\\-（）()【】\\[\\]：:]", "");
    }
}