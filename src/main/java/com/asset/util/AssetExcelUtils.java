package com.asset.util;

import com.asset.common.BusinessException;
import com.asset.vo.asset.AssetVO;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

public final class AssetExcelUtils {
    private AssetExcelUtils() {
    }

    public static void writeAssets(List<AssetVO> assets, HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
            URLEncoder.encode("assets.xlsx", StandardCharsets.UTF_8));
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(200)) {
            Sheet sheet = workbook.createSheet("资产");
            String[] headers = {"资产编码", "资产名称", "分类", "品牌", "型号", "状态", "部门", "使用人", "位置", "单价", "购置日期"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            int index = 1;
            for (AssetVO asset : assets) {
                Row row = sheet.createRow(index++);
                row.createCell(0).setCellValue(text(asset.getAssetCode()));
                row.createCell(1).setCellValue(text(asset.getAssetName()));
                row.createCell(2).setCellValue(text(asset.getCategoryName()));
                row.createCell(3).setCellValue(text(asset.getBrand()));
                row.createCell(4).setCellValue(text(asset.getModel()));
                row.createCell(5).setCellValue(asset.getStatus() == null ? "" : String.valueOf(asset.getStatus()));
                row.createCell(6).setCellValue(text(asset.getDeptName()));
                row.createCell(7).setCellValue(text(asset.getUserName()));
                row.createCell(8).setCellValue(text(asset.getLocation()));
                row.createCell(9).setCellValue(asset.getUnitPrice() == null ? 0 : asset.getUnitPrice().doubleValue());
                row.createCell(10).setCellValue(asset.getPurchaseDate() == null ? "" : asset.getPurchaseDate().toString());
            }
            workbook.write(response.getOutputStream());
            workbook.dispose();
        } catch (IOException ex) {
            throw new BusinessException(500, "资产导出失败");
        }
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
