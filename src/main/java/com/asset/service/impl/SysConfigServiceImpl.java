package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.sys.PageQueryDTO;
import com.asset.dto.sys.SysConfigDTO;
import com.asset.entity.sys.SysConfig;
import com.asset.mapper.sys.SysConfigMapper;
import com.asset.service.sys.SysConfigService;
import com.asset.vo.sys.SysConfigVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {
    @Override
    public PageResult<SysConfigVO> pageConfigs(PageQueryDTO query) {
        Page<SysConfig> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())),
            new LambdaQueryWrapper<SysConfig>().orderByAsc(SysConfig::getConfigKey));
        List<SysConfigVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConfig(Long id, SysConfigDTO dto) {
        SysConfig config = getById(id);
        if (config == null) {
            throw new BusinessException(404, "配置不存在");
        }
        config.setConfigValue(dto.getConfigValue());
        config.setDescription(dto.getDescription());
        updateById(config);
    }

    private SysConfigVO toVO(SysConfig config) {
        SysConfigVO vo = new SysConfigVO();
        BeanUtils.copyProperties(config, vo);
        return vo;
    }

    private int page(Integer page) { return page == null || page < 1 ? 1 : page; }

    private int size(Integer size) { return size == null || size < 1 ? 10 : size; }
}
