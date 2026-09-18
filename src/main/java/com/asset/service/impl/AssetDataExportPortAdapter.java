package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.port.AssetDataExportPort;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssetDataExportPortAdapter implements AssetDataExportPort {
    private final AssetMapper assetMapper;
    private final AssetCategoryMapper categoryMapper;

    @Override
    public Map<String, byte[]> exportBusinessData() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        try {
            files.put("assets.xlsx", workbook(assetMapper.selectList(null),
                    List.of("assetId", "assetCode", "assetName", "categoryId", "brand", "model", "status"),
                    asset -> Arrays.asList(asset.getAssetId(), asset.getAssetCode(), asset.getAssetName(), asset.getCategoryId(), asset.getBrand(), asset.getModel(), asset.getStatus())));
            files.put("categories.xlsx", workbook(categoryMapper.selectList(null),
                    List.of("categoryId", "categoryCode", "categoryName", "parentId", "status"),
                    category -> Arrays.asList(category.getCategoryId(), category.getCategoryCode(), category.getCategoryName(), category.getParentId(), category.getStatus())));
            return files;
        } catch (IOException ex) {
            throw new BusinessException(500, "数据导出失败");
        }
    }

    private <T> byte[] workbook(List<T> data, List<String> headers, Function<T, List<Object>> values) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("data");
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) header.createCell(i).setCellValue(headers.get(i));
            int index = 1;
            for (T item : data) {
                Row row = sheet.createRow(index++);
                List<Object> columns = values.apply(item);
                for (int i = 0; i < columns.size(); i++) row.createCell(i).setCellValue(columns.get(i) == null ? "" : String.valueOf(columns.get(i)));
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }
}