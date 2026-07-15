package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.sys.SysMenuDTO;
import com.asset.entity.sys.SysMenu;
import com.asset.mapper.sys.SysMenuMapper;
import com.asset.service.sys.SysMenuService;
import com.asset.vo.sys.SysMenuVO;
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
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {
    @Override
    public List<SysMenuVO> treeMenus() {
        List<SysMenuVO> nodes = list(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSortOrder).orderByAsc(SysMenu::getMenuId))
            .stream().map(this::toVO).toList();
        return buildTree(nodes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createMenu(SysMenuDTO dto) {
        SysMenu menu = new SysMenu();
        BeanUtils.copyProperties(dto, menu);
        fillDefaults(menu);
        save(menu);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMenu(Long id, SysMenuDTO dto) {
        SysMenu menu = requireMenu(id);
        BeanUtils.copyProperties(dto, menu);
        fillDefaults(menu);
        updateById(menu);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMenu(Long id) {
        requireMenu(id);
        if (count(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id)) > 0) {
            throw new BusinessException(409, "存在子菜单，不能删除");
        }
        removeById(id);
    }

    private List<SysMenuVO> buildTree(List<SysMenuVO> nodes) {
        Map<Long, SysMenuVO> map = new LinkedHashMap<>();
        nodes.forEach(node -> map.put(node.getMenuId(), node));
        List<SysMenuVO> roots = new ArrayList<>();
        for (SysMenuVO node : nodes) {
            SysMenuVO parent = map.get(node.getParentId());
            if (parent == null || node.getParentId() == null || node.getParentId() == 0) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        sort(roots);
        return roots;
    }

    private void sort(List<SysMenuVO> nodes) {
        nodes.sort(Comparator.comparing(SysMenuVO::getSortOrder, Comparator.nullsLast(Integer::compareTo)).thenComparing(SysMenuVO::getMenuId));
        nodes.forEach(node -> sort(node.getChildren()));
    }

    private void fillDefaults(SysMenu menu) {
        menu.setParentId(menu.getParentId() == null ? 0L : menu.getParentId());
        menu.setSortOrder(menu.getSortOrder() == null ? 0 : menu.getSortOrder());
        menu.setVisible(menu.getVisible() == null ? 1 : menu.getVisible());
        menu.setStatus(menu.getStatus() == null ? 1 : menu.getStatus());
    }

    private SysMenu requireMenu(Long id) {
        SysMenu menu = getById(id);
        if (menu == null) {
            throw new BusinessException(404, "菜单不存在");
        }
        return menu;
    }

    private SysMenuVO toVO(SysMenu menu) {
        SysMenuVO vo = new SysMenuVO();
        BeanUtils.copyProperties(menu, vo);
        return vo;
    }
}
