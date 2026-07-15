package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.sys.SysDeptDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.service.sys.SysDeptService;
import com.asset.vo.sys.SysDeptVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SysDeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept> implements SysDeptService {
    private final SysUserMapper userMapper;
    private final AssetMapper assetMapper;

    @Override
    public List<SysDeptVO> treeDepts() {
        List<SysDeptVO> nodes = list(new LambdaQueryWrapper<SysDept>().orderByAsc(SysDept::getSortOrder).orderByAsc(SysDept::getDeptId))
            .stream().map(this::toVO).toList();
        return buildTree(nodes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createDept(SysDeptDTO dto) {
        checkUnique(null, dto.getDeptCode());
        SysDept dept = new SysDept();
        BeanUtils.copyProperties(dto, dept);
        fillDefaults(dept);
        save(dept);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDept(Long id, SysDeptDTO dto) {
        SysDept dept = requireDept(id);
        checkUnique(id, dto.getDeptCode());
        BeanUtils.copyProperties(dto, dept);
        fillDefaults(dept);
        updateById(dept);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDept(Long id) {
        requireDept(id);
        if (count(new LambdaQueryWrapper<SysDept>().eq(SysDept::getParentId, id)) > 0) {
            throw new BusinessException(409, "存在子部门，不能删除");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeptId, id)) > 0) {
            throw new BusinessException(409, "部门已关联用户，不能删除");
        }
        if (assetMapper.selectCount(new LambdaQueryWrapper<Asset>().eq(Asset::getDeptId, id)) > 0) {
            throw new BusinessException(409, "部门已关联资产，不能删除");
        }
        removeById(id);
    }

    private void checkUnique(Long id, String deptCode) {
        if (count(new LambdaQueryWrapper<SysDept>().eq(SysDept::getDeptCode, deptCode).ne(id != null, SysDept::getDeptId, id)) > 0) {
            throw new BusinessException(409, "部门编码已存在");
        }
    }

    private List<SysDeptVO> buildTree(List<SysDeptVO> nodes) {
        Map<Long, SysDeptVO> map = new LinkedHashMap<>();
        nodes.forEach(node -> map.put(node.getDeptId(), node));
        List<SysDeptVO> roots = new ArrayList<>();
        for (SysDeptVO node : nodes) {
            SysDeptVO parent = map.get(node.getParentId());
            if (parent == null || node.getParentId() == null || node.getParentId() == 0) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        sort(roots);
        return roots;
    }

    private void sort(List<SysDeptVO> nodes) {
        nodes.sort(Comparator.comparing(SysDeptVO::getSortOrder, Comparator.nullsLast(Integer::compareTo)).thenComparing(SysDeptVO::getDeptId));
        nodes.forEach(node -> sort(node.getChildren()));
    }

    private void fillDefaults(SysDept dept) {
        dept.setParentId(dept.getParentId() == null ? 0L : dept.getParentId());
        dept.setSortOrder(dept.getSortOrder() == null ? 0 : dept.getSortOrder());
        dept.setStatus(dept.getStatus() == null ? 1 : dept.getStatus());
    }

    private SysDept requireDept(Long id) {
        SysDept dept = getById(id);
        if (dept == null) {
            throw new BusinessException(404, "部门不存在");
        }
        return dept;
    }

    private SysDeptVO toVO(SysDept dept) {
        SysDeptVO vo = new SysDeptVO();
        BeanUtils.copyProperties(dept, vo);
        return vo;
    }
}
