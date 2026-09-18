package com.asset.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.asset.common.port.DirectoryDepartment;
import com.asset.common.port.DirectoryUser;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PortAdapterTest {
    @Mock private SysUserMapper userMapper;
    @Mock private SysDeptMapper deptMapper;
    @Mock private AssetMapper assetMapper;
    @Mock private AssetCategoryMapper categoryMapper;

    @Test
    void shouldMapDirectoryEntitiesAndAvoidQueriesForEmptyInputs() {
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setUsername("operator");
        user.setRealName("Operator");
        user.setDeptId(3L);
        user.setStatus(1);
        SysDept dept = new SysDept();
        dept.setDeptId(3L);
        dept.setDeptCode("OPS");
        dept.setDeptName("Operations");
        dept.setParentId(1L);
        dept.setStatus(1);
        when(userMapper.selectById(7L)).thenReturn(user);
        when(deptMapper.selectById(3L)).thenReturn(dept);

        SysDirectoryPortAdapter adapter = new SysDirectoryPortAdapter(userMapper, deptMapper);

        assertThat(adapter.findUser(7L)).isEqualTo(new DirectoryUser(7L, "operator", "Operator", 3L, 1));
        assertThat(adapter.findDepartment(3L)).isEqualTo(new DirectoryDepartment(3L, "OPS", "Operations", 1L, 1));
        clearInvocations(userMapper, deptMapper);
        assertThat(adapter.findUser(null)).isNull();
        assertThat(adapter.findDepartment(null)).isNull();
        assertThat(adapter.findUserIdsByKeyword(" ")).isEmpty();
        assertThat(adapter.findDepartmentIdsByKeyword(null)).isEmpty();
        assertThat(adapter.findUsersByIds(List.of())).isEmpty();
        assertThat(adapter.findDepartmentsByIds(List.of())).isEmpty();
        verifyNoInteractions(userMapper, deptMapper);
    }

    @Test
    void shouldReportAssetReferenceWithoutQueryingForNullDepartment() {
        AssetReferencePortAdapter adapter = new AssetReferencePortAdapter(assetMapper);
        when(assetMapper.selectCount(any())).thenReturn(1L);

        assertThat(adapter.existsByDepartmentId(9L)).isTrue();
        assertThat(adapter.existsByDepartmentId(null)).isFalse();
    }

    @Test
    void shouldExportStableXlsxFilesThroughAssetDataPort() throws Exception {
        Asset asset = new Asset();
        asset.setAssetId(11L);
        asset.setAssetCode("AST-11");
        asset.setAssetName("Laptop");
        asset.setCategoryId(4L);
        asset.setBrand("Brand");
        asset.setModel("M1");
        asset.setStatus(1);
        AssetCategory category = new AssetCategory();
        category.setCategoryId(4L);
        category.setCategoryCode("ELECTRONIC");
        category.setCategoryName("Electronic");
        category.setParentId(0L);
        category.setStatus(1);
        when(assetMapper.selectList(isNull())).thenReturn(List.of(asset));
        when(categoryMapper.selectList(isNull())).thenReturn(List.of(category));

        Map<String, byte[]> files = new AssetDataExportPortAdapter(assetMapper, categoryMapper).exportBusinessData();

        assertThat(files).containsKeys("assets.xlsx", "categories.xlsx");
        assertThat(files.get("assets.xlsx")).startsWith((byte) 'P', (byte) 'K');
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(files.get("assets.xlsx")))) {
            assertThat(workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue()).isEqualTo("assetId");
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(1).getStringCellValue()).isEqualTo("AST-11");
        }
    }
}
