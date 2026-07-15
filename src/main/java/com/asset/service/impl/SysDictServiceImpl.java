package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.sys.SysDictDTO;
import com.asset.entity.sys.SysDict;
import com.asset.mapper.sys.SysDictMapper;
import com.asset.service.sys.SysDictService;
import com.asset.vo.sys.SysDictVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SysDictServiceImpl extends ServiceImpl<SysDictMapper, SysDict> implements SysDictService {
    @Override
    public List<SysDictVO> listByType(String type) {
        return list(new LambdaQueryWrapper<SysDict>()
            .eq(SysDict::getDictType, type)
            .orderByAsc(SysDict::getSortOrder)
            .orderByAsc(SysDict::getDictId))
            .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createDict(SysDictDTO dto) {
        checkUnique(null, dto);
        SysDict dict = new SysDict();
        BeanUtils.copyProperties(dto, dict);
        fillDefaults(dict);
        save(dict);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDict(Long id, SysDictDTO dto) {
        SysDict dict = requireDict(id);
        checkUnique(id, dto);
        BeanUtils.copyProperties(dto, dict);
        fillDefaults(dict);
        updateById(dict);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDict(Long id) {
        requireDict(id);
        removeById(id);
    }

    private void checkUnique(Long id, SysDictDTO dto) {
        if (count(new LambdaQueryWrapper<SysDict>()
            .eq(SysDict::getDictType, dto.getDictType())
            .eq(SysDict::getDictValue, dto.getDictValue())
            .ne(id != null, SysDict::getDictId, id)) > 0) {
            throw new BusinessException(409, "字典值已存在");
        }
    }

    private void fillDefaults(SysDict dict) {
        dict.setSortOrder(dict.getSortOrder() == null ? 0 : dict.getSortOrder());
        dict.setStatus(dict.getStatus() == null ? 1 : dict.getStatus());
    }

    private SysDict requireDict(Long id) {
        SysDict dict = getById(id);
        if (dict == null) {
            throw new BusinessException(404, "字典不存在");
        }
        return dict;
    }

    private SysDictVO toVO(SysDict dict) {
        SysDictVO vo = new SysDictVO();
        BeanUtils.copyProperties(dict, vo);
        return vo;
    }
}
