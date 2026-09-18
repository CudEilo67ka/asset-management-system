package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.auth.ChangePasswordDTO;
import com.asset.dto.auth.LoginDTO;
import com.asset.dto.auth.RegisterDTO;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysLogLogin;
import com.asset.entity.sys.SysMenu;
import com.asset.entity.sys.SysRole;
import com.asset.entity.sys.SysRoleMenu;
import com.asset.entity.sys.SysUser;
import com.asset.entity.sys.SysUserRole;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysMenuMapper;
import com.asset.mapper.sys.SysRoleMapper;
import com.asset.mapper.sys.SysRoleMenuMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.mapper.sys.SysUserRoleMapper;
import com.asset.security.LoginUser;
import com.asset.service.auth.AuthService;
import com.asset.service.sys.SysLogLoginService;
import com.asset.util.JwtUtils;
import com.asset.util.SecurityUtils;
import com.asset.vo.auth.AuthMenuVO;
import com.asset.vo.auth.AuthUserInfoVO;
import com.asset.vo.auth.LoginVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final SysLogLoginService logLoginService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginDTO dto, HttpServletRequest request) {
        SysUser user = findByUsername(dto.getUsername());
        if (user == null) {
            recordLogin(dto.getUsername(), request, 0, "用户不存在");
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (!Objects.equals(user.getStatus(), 1)) {
            recordLogin(dto.getUsername(), request, 0, "账号已禁用");
            throw new BusinessException(403, "账号已禁用");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            recordLogin(dto.getUsername(), request, 0, "密码错误");
            throw new BusinessException(401, "用户名或密码错误");
        }
        user.setLoginTime(LocalDateTime.now());
        userMapper.updateById(user);
        recordLogin(dto.getUsername(), request, 1, null);
        return issueToken(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO dto, HttpServletRequest request) {
        if (findByUsername(dto.getUsername()) != null) {
            throw new BusinessException(409, "用户名已存在");
        }
        SysRole userRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
            .eq(SysRole::getRoleCode, "ROLE_USER")
            .eq(SysRole::getStatus, 1)
            .last("LIMIT 1"));
        if (userRole == null) {
            throw new BusinessException(500, "普通用户角色未初始化");
        }

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setStatus(1);
        user.setLoginTime(LocalDateTime.now());
        userMapper.insert(user);

        SysUserRole relation = new SysUserRole();
        relation.setUserId(user.getUserId());
        relation.setRoleId(userRole.getRoleId());
        userRoleMapper.insert(relation);

        recordLogin(dto.getUsername(), request, 1, "注册后自动登录");
        return issueToken(user);
    }

    @Override
    public AuthUserInfoVO getCurrentUserInfo() {
        SysUser user = requireEnabledUser(SecurityUtils.currentUserId());
        AuthUserInfoVO vo = new AuthUserInfoVO();
        BeanUtils.copyProperties(user, vo);
        if (user.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(user.getDeptId());
            vo.setDeptName(dept == null ? null : dept.getDeptName());
        }
        List<SysRole> roles = listRoles(user.getUserId());
        vo.setRoleCodes(roles.stream().map(SysRole::getRoleCode).filter(StringUtils::hasText).toList());
        vo.setRoleNames(roles.stream().map(SysRole::getRoleName).filter(StringUtils::hasText).toList());
        List<SysMenu> menus = listMenus(roles);
        vo.setPermissions(menus.stream()
            .map(SysMenu::getPerms)
            .filter(StringUtils::hasText)
            .distinct()
            .toList());
        vo.setMenus(buildMenuTree(menus.stream()
            .filter(menu -> !Objects.equals(menu.getMenuType(), 3))
            .filter(menu -> !Objects.equals(menu.getVisible(), 0))
            .toList()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordDTO dto) {
        SysUser user = requireEnabledUser(SecurityUtils.currentUserId());
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "旧密码错误");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }

    @Override
    public LoginVO refresh() {
        SysUser user = requireEnabledUser(SecurityUtils.currentUserId());
        return issueToken(user);
    }

    @Override
    public LoginUser loadLoginUser(Long userId) {
        SysUser user = requireEnabledUser(userId);
        List<SysRole> roles = listRoles(userId);
        Set<String> authorityCodes = new LinkedHashSet<>();
        roles.stream()
            .map(SysRole::getRoleCode)
            .filter(StringUtils::hasText)
            .forEach(authorityCodes::add);
        listMenus(roles).stream()
            .map(SysMenu::getPerms)
            .filter(StringUtils::hasText)
            .forEach(authorityCodes::add);
        List<SimpleGrantedAuthority> authorities = authorityCodes.stream()
            .map(SimpleGrantedAuthority::new)
            .toList();
        return new LoginUser(user.getUserId(), user.getUsername(), user.getRealName(), authorities);
    }

    @Override
    public List<String> listPermissions(Long userId) {
        return listMenus(listRoles(userId)).stream()
            .map(SysMenu::getPerms)
            .filter(StringUtils::hasText)
            .distinct()
            .toList();
    }

    private LoginVO issueToken(SysUser user) {
        return new LoginVO(jwtUtils.generateToken(user.getUserId(), user.getUsername()), jwtUtils.expireTime());
    }

    private SysUser findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username).last("LIMIT 1"));
    }

    private SysUser requireEnabledUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在或登录已失效");
        }
        if (!Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(403, "账号已禁用");
        }
        return user;
    }

    private List<SysRole> listRoles(Long userId) {
        List<Long> roleIds = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId))
            .stream()
            .map(SysUserRole::getRoleId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
            .in(SysRole::getRoleId, roleIds)
            .eq(SysRole::getStatus, 1)
            .orderByAsc(SysRole::getSortOrder));
    }

    private List<SysMenu> listMenus(List<SysRole> roles) {
        List<Long> roleIds = roles.stream().map(SysRole::getRoleId).filter(Objects::nonNull).toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        List<Long> menuIds = roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds))
            .stream()
            .map(SysRoleMenu::getMenuId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (menuIds.isEmpty()) {
            return List.of();
        }
        return menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
            .in(SysMenu::getMenuId, menuIds)
            .eq(SysMenu::getStatus, 1)
            .orderByAsc(SysMenu::getSortOrder));
    }

    private List<AuthMenuVO> buildMenuTree(List<SysMenu> menus) {
        Map<Long, AuthMenuVO> nodeMap = menus.stream()
            .sorted(Comparator.comparing(SysMenu::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
            .map(this::toMenuVO)
            .collect(Collectors.toMap(AuthMenuVO::getMenuId, Function.identity(), (left, right) -> left));
        Set<Long> childIds = new LinkedHashSet<>();
        nodeMap.values().forEach(node -> {
            if (node.getParentId() != null && nodeMap.containsKey(node.getParentId())) {
                nodeMap.get(node.getParentId()).getChildren().add(node);
                childIds.add(node.getMenuId());
            }
        });
        return nodeMap.values().stream()
            .filter(node -> !childIds.contains(node.getMenuId()))
            .sorted(Comparator.comparing(AuthMenuVO::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    private AuthMenuVO toMenuVO(SysMenu menu) {
        AuthMenuVO vo = new AuthMenuVO();
        BeanUtils.copyProperties(menu, vo);
        return vo;
    }

    private void recordLogin(String username, HttpServletRequest request, Integer status, String failReason) {
        SysLogLogin log = new SysLogLogin();
        log.setUsername(username);
        log.setIpAddress(clientIp(request));
        log.setUserAgent(request == null ? null : request.getHeader("User-Agent"));
        log.setLoginType(1);
        log.setStatus(status);
        log.setFailReason(failReason);
        logLoginService.save(log);
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return StringUtils.hasText(realIp) ? realIp : request.getRemoteAddr();
    }
}
