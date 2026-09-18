package com.asset.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
import com.asset.service.sys.SysLogLoginService;
import com.asset.util.JwtUtils;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceImplTest {
    @Test
    void should_loadRoleCodesAndMenuPermissionsAsAuthorities() {
        SysUserMapper userMapper = mock(SysUserMapper.class);
        SysUserRoleMapper userRoleMapper = mock(SysUserRoleMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        SysRoleMenuMapper roleMenuMapper = mock(SysRoleMenuMapper.class);
        SysMenuMapper menuMapper = mock(SysMenuMapper.class);
        AuthServiceImpl service = new AuthServiceImpl(
            userMapper,
            mock(SysDeptMapper.class),
            userRoleMapper,
            roleMapper,
            roleMenuMapper,
            menuMapper,
            mock(SysLogLoginService.class),
            mock(PasswordEncoder.class),
            mock(JwtUtils.class));

        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUsername("admin");
        user.setRealName("系统管理员");
        user.setStatus(1);
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(1L);
        userRole.setRoleId(1L);
        SysRole role = new SysRole();
        role.setRoleId(1L);
        role.setRoleCode("ROLE_ADMIN");
        role.setStatus(1);
        SysRoleMenu roleMenu = new SysRoleMenu();
        roleMenu.setRoleId(1L);
        roleMenu.setMenuId(10L);
        SysMenu menu = new SysMenu();
        menu.setMenuId(10L);
        menu.setPerms("asset:asset:list");
        menu.setStatus(1);

        when(userMapper.selectById(1L)).thenReturn(user);
        when(userRoleMapper.selectList(any())).thenReturn(List.of(userRole));
        when(roleMapper.selectList(any())).thenReturn(List.of(role));
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(roleMenu));
        when(menuMapper.selectList(any())).thenReturn(List.of(menu));

        LoginUser loginUser = service.loadLoginUser(1L);

        assertThat(loginUser.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly("ROLE_ADMIN", "asset:asset:list");
    }
}
