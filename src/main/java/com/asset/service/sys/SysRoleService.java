package com.asset.service.sys;

import com.asset.common.PageResult;
import com.asset.dto.sys.PageQueryDTO;
import com.asset.dto.sys.SysRoleDTO;
import com.asset.entity.sys.SysRole;
import com.asset.vo.sys.SysRoleVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface SysRoleService extends IService<SysRole> {
    PageResult<SysRoleVO> pageRoles(PageQueryDTO query);

    SysRoleVO getRoleDetail(Long id);

    void createRole(SysRoleDTO dto);

    void updateRole(Long id, SysRoleDTO dto);

    void deleteRole(Long id);
}
