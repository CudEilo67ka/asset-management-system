package com.asset.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {
    private static final Path IMPLEMENTATION_ROOT = Path.of("src/main/java/com/asset/service/impl");
    private static final List<String> BUSINESS_SERVICES = List.of(
        "AssetApplyServiceImpl.java",
        "AssetCheckPlanServiceImpl.java",
        "AssetEventServiceImpl.java",
        "AssetRepairServiceImpl.java",
        "AssetReportServiceImpl.java",
        "AssetReturnServiceImpl.java",
        "AssetScrapServiceImpl.java",
        "AssetTransferServiceImpl.java",
        "AssetImportServiceImpl.java"
    );

    @Test
    void businessServicesMustUsePortsInsteadOfSystemEntitiesOrMappers() throws Exception {
        for (String name : BUSINESS_SERVICES) {
            String source = Files.readString(IMPLEMENTATION_ROOT.resolve(name), StandardCharsets.UTF_8);
            assertThat(source).as(name).doesNotContain("com.asset.entity.sys.", "com.asset.mapper.sys.", "AssetServiceImpl");
        }
    }

    @Test
    void systemServicesMustNotReachIntoAssetMappersOrEntities() throws Exception {
        for (String name : List.of("SysDeptServiceImpl.java", "DataManagementServiceImpl.java")) {
            String source = Files.readString(IMPLEMENTATION_ROOT.resolve(name), StandardCharsets.UTF_8);
            assertThat(source).as(name).doesNotContain("com.asset.entity.asset.", "com.asset.mapper.asset.", "AssetServiceImpl");
        }
    }
}
