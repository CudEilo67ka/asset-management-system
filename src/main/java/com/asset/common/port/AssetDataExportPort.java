package com.asset.common.port;

import java.util.Map;

public interface AssetDataExportPort {
    Map<String, byte[]> exportBusinessData();
}