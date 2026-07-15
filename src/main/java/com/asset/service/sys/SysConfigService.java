package com.asset.service.sys;

import com.asset.common.PageResult;
import com.asset.dto.sys.PageQueryDTO;
import com.asset.dto.sys.SysConfigDTO;
import com.asset.entity.sys.SysConfig;
import com.asset.vo.sys.SysConfigVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface SysConfigService extends IService<SysConfig> {
    PageResult<SysConfigVO> pageConfigs(PageQueryDTO query);

    void updateConfig(Long id, SysConfigDTO dto);
}
