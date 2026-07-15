package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.config.BackupProperties;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.sys.SysBackupJob;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.sys.SysBackupJobMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.service.sys.DataManagementService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.sys.BackupJobVO;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DataManagementServiceImpl implements DataManagementService {
    private final SysBackupJobMapper backupJobMapper;
    private final BackupJobExecutor backupJobExecutor;
    private final BackupProperties backupProperties;
    private final AssetMapper assetMapper;
    private final AssetCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;

    @Override
    public BackupJobVO createBackup() {
        SysBackupJob job = new SysBackupJob();
        job.setJobNo(NoGenerator.next("BAK"));
        job.setUserId(SecurityUtils.currentUserId());
        job.setStatus("QUEUED");
        job.setFileName(job.getJobNo() + ".sql");
        backupJobMapper.insert(job);
        backupJobExecutor.execute(job.getJobId());
        return toVO(job);
    }

    @Override
    public BackupJobVO getBackup(Long jobId) {
        return toVO(requireJob(jobId));
    }

    @Override
    public void downloadBackup(Long jobId, HttpServletResponse response) {
        SysBackupJob job = requireJob(jobId);
        if (!"SUCCEEDED".equals(job.getStatus()) || job.getFilePath() == null) throw new BusinessException(409, "备份文件尚未生成");
        Path root = Path.of(backupProperties.getPath()).toAbsolutePath().normalize();
        Path file = Path.of(job.getFilePath()).toAbsolutePath().normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) throw new BusinessException(404, "备份文件不存在");
        response.setContentType("application/sql");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + URLEncoder.encode(job.getFileName(), StandardCharsets.UTF_8));
        try { Files.copy(file, response.getOutputStream()); } catch (IOException ex) { throw new BusinessException(500, "备份文件下载失败"); }
    }

    @Override
    public void deleteBackup(Long jobId) {
        SysBackupJob job = requireJob(jobId);
        if ("RUNNING".equals(job.getStatus()) || "QUEUED".equals(job.getStatus())) throw new BusinessException(409, "执行中的备份不可删除");
        if (job.getFilePath() != null) {
            try {
                Path root = Path.of(backupProperties.getPath()).toAbsolutePath().normalize();
                Path file = Path.of(job.getFilePath()).toAbsolutePath().normalize();
                if (file.startsWith(root)) Files.deleteIfExists(file);
            } catch (IOException ex) {
                throw new BusinessException(500, "备份文件删除失败");
            }
        }
        backupJobMapper.deleteById(jobId);
    }

    @Override
    public void exportData(HttpServletResponse response) {
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + URLEncoder.encode("asset-data-export.zip", StandardCharsets.UTF_8));
        try (ZipOutputStream zip = new ZipOutputStream(response.getOutputStream())) {
            writeZip(zip, "assets.xlsx", workbook(assetMapper.selectList(null),
                List.of("assetId", "assetCode", "assetName", "categoryId", "brand", "model", "status"),
                asset -> java.util.Arrays.asList(asset.getAssetId(), asset.getAssetCode(), asset.getAssetName(), asset.getCategoryId(), asset.getBrand(), asset.getModel(), asset.getStatus())));
            writeZip(zip, "users.xlsx", workbook(userMapper.selectList(null),
                List.of("userId", "username", "realName", "deptId", "status"),
                user -> java.util.Arrays.asList(user.getUserId(), user.getUsername(), user.getRealName(), user.getDeptId(), user.getStatus())));
            writeZip(zip, "departments.xlsx", workbook(deptMapper.selectList(null),
                List.of("deptId", "deptName", "parentId", "status"),
                dept -> java.util.Arrays.asList(dept.getDeptId(), dept.getDeptName(), dept.getParentId(), dept.getStatus())));
            writeZip(zip, "categories.xlsx", workbook(categoryMapper.selectList(null),
                List.of("categoryId", "categoryCode", "categoryName", "parentId", "status"),
                category -> java.util.Arrays.asList(category.getCategoryId(), category.getCategoryCode(), category.getCategoryName(), category.getParentId(), category.getStatus())));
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

    private void writeZip(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }

    private SysBackupJob requireJob(Long jobId) {
        SysBackupJob job = backupJobMapper.selectById(jobId);
        if (job == null) throw new BusinessException(404, "备份任务不存在");
        return job;
    }

    private BackupJobVO toVO(SysBackupJob job) {
        BackupJobVO vo = new BackupJobVO();
        BeanUtils.copyProperties(job, vo);
        return vo;
    }
}
