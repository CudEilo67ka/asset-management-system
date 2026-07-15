package com.asset.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class FileStorageUtils {
    @Value("${asset.upload.path:uploads}")
    private String uploadPath;

    public String saveRepairImages(MultipartFile[] files) {
        if (files == null || files.length == 0) {
            return null;
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            urls.add(saveRepairImage(file));
        }
        return urls.isEmpty() ? null : String.join(",", urls);
    }

    private String saveRepairImage(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(originalFilename);
        String filename = UUID.randomUUID() + (StringUtils.hasText(ext) ? "." + ext : "");
        String datePath = LocalDate.now().toString();
        Path dir = Path.of(uploadPath, "repair", datePath);
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename));
        } catch (IOException ex) {
            throw new RuntimeException("文件保存失败", ex);
        }
        return "/uploads/repair/" + datePath + "/" + filename;
    }
}
