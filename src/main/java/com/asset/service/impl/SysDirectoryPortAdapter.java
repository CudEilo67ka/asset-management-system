package com.asset.service.impl;

import com.asset.common.port.DirectoryDepartment;
import com.asset.common.port.DirectoryPort;
import com.asset.common.port.DirectoryUser;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class SysDirectoryPortAdapter implements DirectoryPort {
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;

    @Override
    public DirectoryUser findUser(Long userId) {
        return toUser(userId == null ? null : userMapper.selectById(userId));
    }

    @Override
    public List<Long> findUserIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) return List.of();
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .like(SysUser::getUsername, keyword)
                .or()
                .like(SysUser::getRealName, keyword))
            .stream()
            .map(SysUser::getUserId)
            .toList();
    }

    @Override
    public Map<Long, DirectoryUser> findUsersByIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) return Map.of();
        return userMapper.selectBatchIds(userIds).stream()
                .map(this::toUser)
                .collect(Collectors.toMap(DirectoryUser::userId, Function.identity(), (left, right) -> left));
    }

    @Override
    public DirectoryDepartment findDepartment(Long deptId) {
        return toDepartment(deptId == null ? null : deptMapper.selectById(deptId));
    }

    @Override
    public List<Long> findDepartmentIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) return List.of();
        return deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                .like(SysDept::getDeptName, keyword)
                .or()
                .like(SysDept::getDeptCode, keyword))
            .stream()
            .map(SysDept::getDeptId)
            .toList();
    }

    @Override
    public Map<Long, DirectoryDepartment> findDepartmentsByIds(Collection<Long> deptIds) {
        if (deptIds == null || deptIds.isEmpty()) return Map.of();
        return deptMapper.selectBatchIds(deptIds).stream()
                .map(this::toDepartment)
                .collect(Collectors.toMap(DirectoryDepartment::deptId, Function.identity(), (left, right) -> left));
    }

    @Override
    public List<DirectoryDepartment> findAllDepartments() {
        return deptMapper.selectList(null).stream().map(this::toDepartment).toList();
    }

    private DirectoryUser toUser(SysUser user) {
        return user == null ? null : new DirectoryUser(user.getUserId(), user.getUsername(), user.getRealName(), user.getDeptId(), user.getStatus());
    }

    private DirectoryDepartment toDepartment(SysDept dept) {
        return dept == null ? null : new DirectoryDepartment(dept.getDeptId(), dept.getDeptCode(), dept.getDeptName(), dept.getParentId(), dept.getStatus());
    }
}