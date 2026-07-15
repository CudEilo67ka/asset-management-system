package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.asset.AssetCreateDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.asset.AssetImportBatch;
import com.asset.entity.asset.AssetImportRow;
import com.asset.infra.redis.RedisCoordinator;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetImportBatchMapper;
import com.asset.mapper.asset.AssetImportRowMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.service.asset.AssetImportService;
import com.asset.service.asset.AssetService;
import com.asset.util.AssetImportSchema;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetImportPreviewVO;
import com.asset.vo.asset.AssetImportResultVO;
import com.asset.vo.asset.AssetImportRowVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AssetImportServiceImpl implements AssetImportService {
    private final AssetImportBatchMapper batchMapper;
    private final AssetImportRowMapper rowMapper;
    private final AssetCategoryMapper categoryMapper;
    private final AssetMapper assetMapper;
    private final AssetService assetService;
    private final ObjectMapper objectMapper;
    private final RedisCoordinator redisCoordinator;

    @Value("${asset.upload.path:uploads}")
    private String uploadPath;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetImportPreviewVO preview(MultipartFile file) {
        validateFile(file);
        return createPreview(file.getOriginalFilename(), bytes(file));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetImportPreviewVO createPreviewDraft(String originalFileName, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) throw new BusinessException("预览数据不能为空");
        if (rows.size() > 500) throw new BusinessException("单次 AI 预览最多支持 500 行");
        String filename = normalizeFilename(originalFileName);
        return createPreview(filename, workbook(rows));
    }

    private AssetImportPreviewVO createPreview(String originalFileName, byte[] bytes) {
        AssetImportBatch batch = new AssetImportBatch();
        batch.setBatchNo(NoGenerator.next("IMP"));
        batch.setUserId(SecurityUtils.currentUserId());
        batch.setOriginalFileName(originalFileName);
        batch.setFileHash(sha256(bytes));
        batch.setStatus("PARSING");
        batch.setExpireTime(LocalDateTime.now().plusDays(7));
        batch.setVersion(0);
        batchMapper.insert(batch);
        batch.setStoredFilePath(store(batch.getBatchNo(), originalFileName, bytes));
        List<AssetImportRow> parsedRows = parse(batch.getBatchId(), bytes);
        parsedRows.forEach(rowMapper::insert);
        int valid = (int) parsedRows.stream().filter(row -> "VALID".equals(row.getStatus())).count();
        batch.setTotalRows(parsedRows.size());
        batch.setValidRows(valid);
        batch.setErrorRows(parsedRows.size() - valid);
        batch.setImportedRows(0);
        batch.setStatus("PREVIEW_READY");
        batchMapper.updateById(batch);
        return previewVO(batch, parsedRows.stream().limit(100).toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetImportResultVO confirm(Long batchId, String idempotencyKey) {
        if (!StringUtils.hasText(idempotencyKey) || idempotencyKey.length() > 64) {
            throw new BusinessException("Idempotency-Key 不能为空且长度不能超过64");
        }
        return redisCoordinator.withRequiredLock("lock:asset-import:" + batchId, Duration.ofMinutes(2), () -> {
            AssetImportBatch batch = ownedBatch(batchId);
            if (StringUtils.hasText(batch.getIdempotencyKey())) {
                if (!batch.getIdempotencyKey().equals(idempotencyKey)) throw new BusinessException(409, "批次已被确认");
                return resultVO(batch);
            }
            if (!"PREVIEW_READY".equals(batch.getStatus()) || batch.getExpireTime().isBefore(LocalDateTime.now())) {
                throw new BusinessException(409, "导入批次不可确认或已过期");
            }
            batch.setIdempotencyKey(idempotencyKey);
            batch.setStatus("CONFIRMING");
            batchMapper.updateById(batch);
            List<AssetImportRow> rows = rowMapper.selectList(new LambdaQueryWrapper<AssetImportRow>()
                .eq(AssetImportRow::getBatchId, batchId).eq(AssetImportRow::getStatus, "VALID")
                .orderByAsc(AssetImportRow::getRowNo));
            int imported = 0;
            for (AssetImportRow row : rows) {
                Long assetId = assetService.createImportedAsset(toDTO(map(row.getNormalizedData())));
                row.setAssetId(assetId);
                row.setStatus("IMPORTED");
                rowMapper.updateById(row);
                imported++;
            }
            batch.setImportedRows(imported);
            batch.setStatus(batch.getErrorRows() > 0 ? "PARTIAL_SUCCEEDED" : "SUCCEEDED");
            batch.setResultMessage("成功导入 " + imported + " 条，错误 " + batch.getErrorRows() + " 条");
            batchMapper.updateById(batch);
            redisCoordinator.put("idempotency:asset-import:" + idempotencyKey, batch.getBatchNo(), Duration.ofDays(7));
            return resultVO(batch);
        });
    }

    @Override
    public AssetImportResultVO result(Long batchId) {
        return resultVO(ownedBatch(batchId));
    }

    @Override
    public void writeErrors(Long batchId, HttpServletResponse response) {
        AssetImportBatch batch = ownedBatch(batchId);
        List<AssetImportRow> rows = rowMapper.selectList(new LambdaQueryWrapper<AssetImportRow>()
            .eq(AssetImportRow::getBatchId, batchId).eq(AssetImportRow::getStatus, "ERROR").orderByAsc(AssetImportRow::getRowNo));
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("导入错误");
            writeRow(sheet.createRow(0), List.of("行号", "原始数据", "错误原因"));
            int index = 1;
            for (AssetImportRow item : rows) {
                writeRow(sheet.createRow(index++), List.of(String.valueOf(item.getRowNo()), item.getRawData(), item.getErrorData()));
            }
            download(response, batch.getBatchNo() + "-errors.xlsx");
            workbook.write(response.getOutputStream());
        } catch (IOException ex) {
            throw new BusinessException(500, "错误报告生成失败");
        }
    }

    @Override
    public void writeTemplate(HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("资产导入模板");
            writeRow(sheet.createRow(0), AssetImportSchema.headers());
            writeRow(sheet.createRow(1), List.of("", "开发笔记本", "ELECTRONIC", "Lenovo", "T14", "台", "8000.00",
                "2026-07-01", "A栋301", "2029-06-30", "示例供应商", "36", "示例数据，请删除"));
            download(response, "asset-import-template.xlsx");
            workbook.write(response.getOutputStream());
        } catch (IOException ex) {
            throw new BusinessException(500, "模板生成失败");
        }
    }

    private List<AssetImportRow> parse(Long batchId, byte[] bytes) {
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            Map<Integer, String> headers = headers(sheet.getRow(0));
            List<AssetImportRow> result = new ArrayList<>();
            Set<String> codes = new HashSet<>();
            for (int index = 1; index <= sheet.getLastRowNum(); index++) {
                Row source = sheet.getRow(index);
                if (source == null || blank(source)) continue;
                Map<String, Object> raw = values(source, headers);
                List<String> errors = new ArrayList<>();
                Map<String, Object> normalized = normalize(raw, errors, codes);
                AssetImportRow row = new AssetImportRow();
                row.setBatchId(batchId);
                row.setRowNo(index + 1);
                row.setRawData(json(raw));
                row.setNormalizedData(json(normalized));
                row.setErrorData(errors.isEmpty() ? null : json(errors));
                row.setStatus(errors.isEmpty() ? "VALID" : "ERROR");
                result.add(row);
            }
            return result;
        } catch (IOException ex) {
            throw new BusinessException("Excel 文件解析失败");
        }
    }

    private Map<String, Object> normalize(Map<String, Object> raw, List<String> errors, Set<String> codes) {
        Map<String, Object> data = new LinkedHashMap<>(raw);
        if (!StringUtils.hasText(text(raw.get("assetName")))) errors.add("资产名称不能为空");
        String code = text(raw.get("assetCode"));
        if (StringUtils.hasText(code)) {
            if (!codes.add(code)) errors.add("文件内资产编码重复");
            if (assetMapper.selectCount(new LambdaQueryWrapper<Asset>().eq(Asset::getAssetCode, code)) > 0) errors.add("资产编码已存在");
        }
        String categoryValue = text(raw.get("categoryCode"));
        AssetCategory category = StringUtils.hasText(categoryValue) ? categoryMapper.selectOne(
            new LambdaQueryWrapper<AssetCategory>().and(value -> value.eq(AssetCategory::getCategoryCode, categoryValue)
                .or().eq(AssetCategory::getCategoryName, categoryValue)).last("LIMIT 1")) : null;
        if (category == null) errors.add("资产分类不存在"); else data.put("categoryId", category.getCategoryId());
        parseDecimal(data, "unitPrice", errors);
        parseInteger(data, "usefulLife", errors);
        parseDate(data, "purchaseDate", errors);
        parseDate(data, "warrantyEnd", errors);
        return data;
    }

    private AssetCreateDTO toDTO(Map<String, Object> data) {
        AssetCreateDTO dto = new AssetCreateDTO();
        dto.setAssetCode(text(data.get("assetCode")));
        dto.setAssetName(text(data.get("assetName")));
        dto.setCategoryId(Long.valueOf(text(data.get("categoryId"))));
        dto.setBrand(text(data.get("brand")));
        dto.setModel(text(data.get("model")));
        dto.setUnit(text(data.get("unit")));
        dto.setUnitPrice(decimal(data.get("unitPrice")));
        dto.setPurchaseDate(date(data.get("purchaseDate")));
        dto.setLocation(text(data.get("location")));
        dto.setWarrantyEnd(date(data.get("warrantyEnd")));
        dto.setSupplier(text(data.get("supplier")));
        dto.setUsefulLife(integer(data.get("usefulLife")));
        dto.setRemark(text(data.get("remark")));
        dto.setQuantity(1);
        return dto;
    }

    private AssetImportBatch ownedBatch(Long batchId) {
        AssetImportBatch batch = batchMapper.selectById(batchId);
        if (batch == null) throw new BusinessException(404, "导入批次不存在");
        if (!SecurityUtils.currentUserId().equals(batch.getUserId())) throw new BusinessException(403, "无权访问该导入批次");
        return batch;
    }

    private AssetImportPreviewVO previewVO(AssetImportBatch batch, List<AssetImportRow> rows) {
        AssetImportPreviewVO vo = new AssetImportPreviewVO();
        vo.setBatchId(batch.getBatchId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setStatus(batch.getStatus());
        vo.setTotalRows(batch.getTotalRows());
        vo.setValidRows(batch.getValidRows());
        vo.setErrorRows(batch.getErrorRows());
        vo.setExpireTime(batch.getExpireTime());
        vo.setRows(rows.stream().map(row -> new AssetImportRowVO(row.getRowNo(), row.getStatus(),
            map(row.getNormalizedData()), list(row.getErrorData()))).toList());
        return vo;
    }

    private AssetImportResultVO resultVO(AssetImportBatch batch) {
        AssetImportResultVO vo = new AssetImportResultVO();
        vo.setBatchId(batch.getBatchId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setStatus(batch.getStatus());
        vo.setTotalRows(batch.getTotalRows());
        vo.setValidRows(batch.getValidRows());
        vo.setErrorRows(batch.getErrorRows());
        vo.setImportedRows(batch.getImportedRows());
        vo.setMessage(batch.getResultMessage());
        return vo;
    }

    private Map<Integer, String> headers(Row row) {
        if (row == null) throw new BusinessException("Excel 不包含表头");
        Map<Integer, String> result = new HashMap<>();
        for (Cell cell : row) {
            String value = cell.toString().trim();
            String normalized = AssetImportSchema.exactTarget(value);
            if (normalized != null) result.put(cell.getColumnIndex(), normalized);
        }
        if (!result.containsValue("assetName") || !result.containsValue("categoryCode")) {
            throw new BusinessException("Excel 必须包含 assetName 和 categoryCode 列");
        }
        return result;
    }

    private Map<String, Object> values(Row row, Map<Integer, String> headers) {
        Map<String, Object> values = new LinkedHashMap<>();
        headers.forEach((index, name) -> values.put(name, cell(row.getCell(index))));
        return values;
    }

    private String cell(Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC) return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
        return cell.toString().trim();
    }

    private boolean blank(Row row) {
        for (Cell cell : row) if (StringUtils.hasText(cell(cell))) return false;
        return true;
    }

    private void parseDecimal(Map<String, Object> data, String key, List<String> errors) {
        String value = text(data.get(key));
        if (!StringUtils.hasText(value)) return;
        try { data.put(key, new BigDecimal(value)); } catch (Exception ex) { errors.add(key + " 格式错误"); }
    }

    private void parseInteger(Map<String, Object> data, String key, List<String> errors) {
        String value = text(data.get(key));
        if (!StringUtils.hasText(value)) return;
        try { data.put(key, Integer.valueOf(value)); } catch (Exception ex) { errors.add(key + " 格式错误"); }
    }

    private void parseDate(Map<String, Object> data, String key, List<String> errors) {
        String value = text(data.get(key));
        if (!StringUtils.hasText(value)) return;
        try { data.put(key, LocalDate.parse(value)); } catch (Exception ex) { errors.add(key + " 必须为 yyyy-MM-dd"); }
    }

    private byte[] workbook(List<Map<String, Object>> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("AI 导入预览");
            writeRow(sheet.createRow(0), AssetImportSchema.headers());
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                Map<String, Object> values = rows.get(rowIndex);
                if (values == null) throw new BusinessException("第 " + (rowIndex + 1) + " 行数据不能为空");
                Row row = sheet.createRow(rowIndex + 1);
                for (int column = 0; column < AssetImportSchema.headers().size(); column++) {
                    Object value = values.get(AssetImportSchema.headers().get(column));
                    row.createCell(column).setCellValue(value == null ? "" : String.valueOf(value));
                }
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException(500, "生成 AI 导入预览文件失败");
        }
    }

    private String normalizeFilename(String originalFileName) {
        String value = StringUtils.hasText(originalFileName) ? originalFileName.trim() : "ai-import-preview.xlsx";
        try {
            value = Path.of(value).getFileName().toString();
        } catch (RuntimeException ex) {
            throw new BusinessException("预览文件名不合法");
        }
        if (!value.toLowerCase().endsWith(".xlsx")) value = value + ".xlsx";
        return value;
    }
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException("请选择 Excel 文件");
        String name = file.getOriginalFilename();
        if (!StringUtils.hasText(name) || !name.toLowerCase().endsWith(".xlsx")) throw new BusinessException("仅支持 xlsx 文件");
    }

    private byte[] bytes(MultipartFile file) {
        try { return file.getBytes(); } catch (IOException ex) { throw new BusinessException("读取上传文件失败"); }
    }

    private String store(String batchNo, String originalName, byte[] bytes) {
        try {
            Path dir = Path.of(uploadPath, "imports", LocalDate.now().toString());
            Files.createDirectories(dir);
            String filename = batchNo + "-" + (StringUtils.hasText(originalName) ? Path.of(originalName).getFileName() : "import.xlsx");
            Path path = dir.resolve(filename);
            Files.write(path, bytes);
            return path.toString();
        } catch (IOException ex) {
            throw new BusinessException(500, "保存导入文件失败");
        }
    }

    private String sha256(byte[] bytes) {
        try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception ex) { throw new BusinessException(500, "文件摘要计算失败"); }
    }

    private String json(Object value) {
        try { return objectMapper.writeValueAsString(value); } catch (Exception ex) { throw new BusinessException(500, "导入数据序列化失败"); }
    }

    private Map<String, Object> map(String value) {
        if (!StringUtils.hasText(value)) return Map.of();
        try { return objectMapper.readValue(value, new TypeReference<>() {}); } catch (Exception ex) { return Map.of(); }
    }

    private List<String> list(String value) {
        if (!StringUtils.hasText(value)) return List.of();
        try { return objectMapper.readValue(value, new TypeReference<>() {}); } catch (Exception ex) { return List.of(value); }
    }

    private String text(Object value) { return value == null ? null : String.valueOf(value).trim(); }
    private BigDecimal decimal(Object value) { return !StringUtils.hasText(text(value)) ? null : new BigDecimal(text(value)); }
    private Integer integer(Object value) { return !StringUtils.hasText(text(value)) ? null : Integer.valueOf(text(value)); }
    private LocalDate date(Object value) { return !StringUtils.hasText(text(value)) ? null : LocalDate.parse(text(value)); }

    private void writeRow(Row row, List<String> values) {
        for (int i = 0; i < values.size(); i++) row.createCell(i).setCellValue(values.get(i));
    }

    private void download(HttpServletResponse response, String filename) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
    }
}
