package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.sys.PageQueryDTO;
import com.asset.dto.sys.SysRoleDTO;
import com.asset.entity.sys.SysRole;
import com.asset.entity.sys.SysRoleMenu;
import com.asset.entity.sys.SysUserRole;
import com.asset.mapper.sys.SysRoleMapper;
import com.asset.mapper.sys.SysRoleMenuMapper;
import com.asset.mapper.sys.SysUserRoleMapper;
import com.asset.service.sys.SysRoleService;
import com.asset.vo.sys.SysRoleVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;

    @Override
    public PageResult<SysRoleVO> pageRoles(PageQueryDTO query) {
        Page<SysRole> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())),
            new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getSortOrder).orderByDesc(SysRole::getCreateTime));
        List<SysRoleVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    @Override
    public SysRoleVO getRoleDetail(Long id) {
        return toVO(requireRole(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createRole(SysRoleDTO dto) {
        checkUnique(null, dto);
        SysRole role = new SysRole();
        BeanUtils.copyProperties(dto, role);
        role.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(role);
        saveMenus(role.getRoleId(), dto.getMenuIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(Long id, SysRoleDTO dto) {
        SysRole role = requireRole(id);
        checkUnique(id, dto);
        BeanUtils.copyProperties(dto, role);
        role.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        updateById(role);
        saveMenus(id, dto.getMenuIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id) {
        requireRole(id);
        if (userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id)) > 0) {
            throw new BusinessException(409, "角色已关联用户，不能删除");
        }
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        removeById(id);
    }

    private void checkUnique(Long id, SysRoleDTO dto) {
        if (count(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleName, dto.getRoleName()).ne(id != null, SysRole::getRoleId, id)) > 0) {
            throw new BusinessException(409, "角色名称已存在");
        }
        if (count(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, dto.getRoleCode()).ne(id != null, SysRole::getRoleId, id)) > 0) {
            throw new BusinessException(409, "角色编码已存在");
        }
    }

    private SysRole requireRole(Long id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }
        return role;
    }

    private void saveMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        menuIds.stream().filter(Objects::nonNull).distinct().forEach(menuId -> {
            SysRoleMenu relation = new SysRoleMenu();
            relation.setRoleId(roleId);
            relation.setMenuId(menuId);
            roleMenuMapper.insert(relation);
        });
    }

    private SysRoleVO toVO(SysRole role) {
        SysRoleVO vo = new SysRoleVO();
        BeanUtils.copyProperties(role, vo);
        vo.setMenuIds(roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, role.getRoleId()))
            .stream().map(SysRoleMenu::getMenuId).toList());
        return vo;
    }

    private int page(Integer page) { return page == null || page < 1 ? 1 : page; }

    private int size(Integer size) { return size == null || size < 1 ? 10 : size; }
}
