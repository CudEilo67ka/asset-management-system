package com.asset.service.asset;

import com.asset.vo.asset.AssetImportPreviewVO;
import com.asset.vo.asset.AssetImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface AssetImportService {
    AssetImportPreviewVO preview(MultipartFile file);
    AssetImportPreviewVO createPreviewDraft(String originalFileName, List<Map<String, Object>> rows);
    AssetImportResultVO confirm(Long batchId, String idempotencyKey);
    AssetImportResultVO result(Long batchId);
    void writeErrors(Long batchId, HttpServletResponse response);
    void writeTemplate(HttpServletResponse response);
}
