package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.sys.SysUserCreateDTO;
import com.asset.dto.sys.SysUserQueryDTO;
import com.asset.dto.sys.SysUserStatusDTO;
import com.asset.dto.sys.SysUserUpdateDTO;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysRole;
import com.asset.entity.sys.SysUser;
import com.asset.entity.sys.SysUserRole;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysRoleMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.mapper.sys.SysUserRoleMapper;
import com.asset.service.sys.SysUserService;
import com.asset.vo.sys.SysUserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {
    private static final String DEFAULT_PASSWORD = "Admin123";

    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysDeptMapper deptMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<SysUserVO> pageUsers(SysUserQueryDTO query) {
        Page<SysUser> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), wrapper(query));
        List<SysUserVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    @Override
    public SysUserVO getUserDetail(Long id) {
        return toVO(requireUser(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createUser(SysUserCreateDTO dto) {
        if (count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername())) > 0) {
            throw new BusinessException(409, "用户名已存在");
        }
        SysUser user = new SysUser();
        BeanUtils.copyProperties(dto, user);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setStatus(1);
        save(user);
        saveRoles(user.getUserId(), dto.getRoleIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long id, SysUserUpdateDTO dto) {
        SysUser user = requireUser(id);
        BeanUtils.copyProperties(dto, user);
        updateById(user);
        saveRoles(id, dto.getRoleIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableUser(Long id) {
        SysUser user = requireUser(id);
        user.setStatus(0);
        updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id) {
        SysUser user = requireUser(id);
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, SysUserStatusDTO dto) {
        if (dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)) {
            throw new BusinessException("用户状态不允许");
        }
        SysUser user = requireUser(id);
        user.setStatus(dto.getStatus());
        updateById(user);
    }

    private LambdaQueryWrapper<SysUser> wrapper(SysUserQueryDTO query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
            .eq(query.getDeptId() != null, SysUser::getDeptId, query.getDeptId())
            .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
            .orderByDesc(SysUser::getCreateTime);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w
                .like(SysUser::getUsername, query.getKeyword())
                .or()
                .like(SysUser::getRealName, query.getKeyword()));
        } else {
            wrapper
                .like(StringUtils.hasText(query.getUsername()), SysUser::getUsername, query.getUsername())
                .like(StringUtils.hasText(query.getRealName()), SysUser::getRealName, query.getRealName());
        }
        return wrapper;
    }

    private SysUser requireUser(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private void saveRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        roleIds.stream().filter(Objects::nonNull).distinct().forEach(roleId -> {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(userId);
            relation.setRoleId(roleId);
            userRoleMapper.insert(relation);
        });
    }

    private SysUserVO toVO(SysUser user) {
        SysUserVO vo = new SysUserVO();
        BeanUtils.copyProperties(user, vo);
        if (user.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(user.getDeptId());
            vo.setDeptName(dept == null ? null : dept.getDeptName());
        }
        List<Long> roleIds = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getUserId()))
            .stream().map(SysUserRole::getRoleId).toList();
        vo.setRoleIds(roleIds);
        if (!roleIds.isEmpty()) {
            Map<Long, String> names = roleMapper.selectBatchIds(roleIds).stream().collect(Collectors.toMap(SysRole::getRoleId, SysRole::getRoleName));
            vo.setRoleNames(roleIds.stream().map(names::get).filter(Objects::nonNull).collect(Collectors.joining(",")));
        } else {
            vo.setRoleNames("");
        }
        return vo;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
