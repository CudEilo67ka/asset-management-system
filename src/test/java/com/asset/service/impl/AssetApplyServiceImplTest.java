package com.asset.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.common.BusinessException;
import com.asset.dto.asset.AssetApplyApproveDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetApply;
import com.asset.entity.asset.AssetApplyItem;
import com.asset.infra.redis.RedisCoordinator;
import com.asset.mapper.asset.AssetApplyItemMapper;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.security.LoginUser;
import com.asset.service.asset.AssetEventService;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AssetApplyServiceImplTest {
    private AssetServiceImpl assetService;
    private AssetApplyItemMapper itemMapper;
    private RedisCoordinator redisCoordinator;
    private AssetEventService eventService;
    private AssetApplyServiceImpl service;

    @BeforeEach
    void setUp() {
        assetService = mock(AssetServiceImpl.class);
        itemMapper = mock(AssetApplyItemMapper.class);
        redisCoordinator = mock(RedisCoordinator.class);
        eventService = mock(AssetEventService.class);
        service = spy(new AssetApplyServiceImpl(assetService, itemMapper, redisCoordinator, eventService,
            mock(SysUserMapper.class), mock(SysDeptMapper.class), mock(AssetCategoryMapper.class)));
        LoginUser user = new LoginUser(99L, "approver", "审批人", List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        doAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get())
            .when(redisCoordinator).withRequiredLock(anyString(), any(Duration.class), any());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_assignAllAssets_when_multiAssetApprovalIsValid() {
        AssetApply apply = pendingApply(2);
        Asset first = inStockAsset(101L);
        Asset second = inStockAsset(102L);
        doReturn(apply).when(service).getById(1L);
        doReturn(true).when(service).updateById(any(AssetApply.class));
        when(assetService.listByIds(List.of(101L, 102L))).thenReturn(List.of(first, second));
        when(assetService.updateById(any(Asset.class))).thenReturn(true);
        AssetApplyApproveDTO dto = approveDto(List.of(101L, 102L));

        service.approveApply(1L, dto);

        assertThat(apply.getStatus()).isEqualTo(2);
        assertThat(apply.getAssetId()).isEqualTo(101L);
        assertThat(first.getStatus()).isEqualTo(AssetServiceImpl.STATUS_IN_USE);
        assertThat(second.getStatus()).isEqualTo(AssetServiceImpl.STATUS_IN_USE);
        assertThat(first.getUserId()).isEqualTo(20L);
        verify(itemMapper, times(2)).insert(any(AssetApplyItem.class));
        verify(eventService, times(2)).recordStatusChange(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    void should_rejectApproval_when_assetCountDoesNotMatch() {
        doReturn(pendingApply(2)).when(service).getById(1L);

        assertThatThrownBy(() -> service.approveApply(1L, approveDto(List.of(101L))))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("数量必须等于");
    }

    private AssetApply pendingApply(int count) {
        AssetApply apply = new AssetApply();
        apply.setApplyId(1L);
        apply.setUserId(20L);
        apply.setDeptId(30L);
        apply.setCategoryId(10L);
        apply.setApplyCount(count);
        apply.setStatus(1);
        return apply;
    }

    private Asset inStockAsset(Long id) {
        Asset asset = new Asset();
        asset.setAssetId(id);
        asset.setCategoryId(10L);
        asset.setStatus(AssetServiceImpl.STATUS_IN_STOCK);
        return asset;
    }

    private AssetApplyApproveDTO approveDto(List<Long> assetIds) {
        AssetApplyApproveDTO dto = new AssetApplyApproveDTO();
        dto.setStatus(2);
        dto.setAssetIds(assetIds);
        dto.setApproveComment("通过");
        return dto;
    }
}
