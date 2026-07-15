package com.asset.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.asset.common.BusinessException;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.asset.AssetImportBatch;
import com.asset.entity.asset.AssetImportRow;
import com.asset.infra.redis.RedisCoordinator;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetImportBatchMapper;
import com.asset.mapper.asset.AssetImportRowMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.security.LoginUser;
import com.asset.service.asset.AssetService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AssetImportServiceImplTest {
    @Mock private AssetImportBatchMapper batchMapper;
    @Mock private AssetImportRowMapper rowMapper;
    @Mock private AssetCategoryMapper categoryMapper;
    @Mock private AssetMapper assetMapper;
    @Mock private AssetService assetService;
    @Mock private RedisCoordinator redisCoordinator;

    @TempDir private Path tempDir;

    private AssetImportServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AssetImportServiceImpl(batchMapper, rowMapper, categoryMapper, assetMapper, assetService,
            new ObjectMapper(), redisCoordinator);
        ReflectionTestUtils.setField(service, "uploadPath", tempDir.toString());
        LoginUser user = new LoginUser(99L, "tester", "测试用户", List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_createPreviewDraftThroughExistingDeterministicParserWithoutWritingAssets() {
        AssetCategory category = new AssetCategory();
        category.setCategoryId(20L);
        category.setCategoryCode("ELECTRONIC");
        category.setCategoryName("电子设备");
        when(categoryMapper.selectOne(any())).thenReturn(category);
        when(batchMapper.insert(any(AssetImportBatch.class))).thenAnswer(invocation -> {
            AssetImportBatch batch = invocation.getArgument(0);
            batch.setBatchId(10L);
            return 1;
        });
        when(rowMapper.insert(any(AssetImportRow.class))).thenReturn(1);
        when(batchMapper.updateById(any(AssetImportBatch.class))).thenReturn(1);

        var preview = service.createPreviewDraft("ai-source", List.of(Map.of(
            "assetName", "开发笔记本",
            "categoryCode", "ELECTRONIC",
            "unitPrice", "8000.00"
        )));

        assertThat(preview.getBatchId()).isEqualTo(10L);
        assertThat(preview.getStatus()).isEqualTo("PREVIEW_READY");
        assertThat(preview.getTotalRows()).isEqualTo(1);
        assertThat(preview.getValidRows()).isEqualTo(1);
        assertThat(preview.getErrorRows()).isZero();
        assertThat(preview.getRows()).singleElement().satisfies(row -> {
            assertThat(row.getStatus()).isEqualTo("VALID");
            assertThat(row.getData()).containsEntry("categoryId", 20);
        });
        verify(assetService, never()).createImportedAsset(any());
    }
    @Test
    void should_returnExistingResult_when_confirmUsesSameIdempotencyKey() {
        stubLock();
        AssetImportBatch batch = batch("same-key");
        batch.setStatus("SUCCEEDED");
        batch.setImportedRows(2);
        when(batchMapper.selectById(1L)).thenReturn(batch);

        var result = service.confirm(1L, "same-key");

        assertThat(result.getStatus()).isEqualTo("SUCCEEDED");
        assertThat(result.getImportedRows()).isEqualTo(2);
        verifyNoInteractions(rowMapper, assetService);
    }

    @Test
    void should_rejectConfirmation_when_idempotencyKeyDiffers() {
        stubLock();
        AssetImportBatch batch = batch("first-key");
        when(batchMapper.selectById(1L)).thenReturn(batch);

        assertThatThrownBy(() -> service.confirm(1L, "second-key"))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(409);
    }

    @Test
    void should_rejectConfirmation_when_idempotencyKeyIsBlank() {
        assertThatThrownBy(() -> service.confirm(1L, " "))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("Idempotency-Key");
        verifyNoInteractions(redisCoordinator);
    }

    private AssetImportBatch batch(String idempotencyKey) {
        AssetImportBatch batch = new AssetImportBatch();
        batch.setBatchId(1L);
        batch.setBatchNo("IMP-TEST-1");
        batch.setUserId(99L);
        batch.setIdempotencyKey(idempotencyKey);
        batch.setTotalRows(2);
        batch.setValidRows(2);
        batch.setErrorRows(0);
        return batch;
    }

    private void stubLock() {
        doAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get())
            .when(redisCoordinator).withRequiredLock(anyString(), any(Duration.class), any());
    }
}
