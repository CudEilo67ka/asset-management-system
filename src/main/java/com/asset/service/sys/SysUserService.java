package com.asset.service.sys;

import com.asset.common.PageResult;
import com.asset.dto.sys.SysUserCreateDTO;
import com.asset.dto.sys.SysUserQueryDTO;
import com.asset.dto.sys.SysUserStatusDTO;
import com.asset.dto.sys.SysUserUpdateDTO;
import com.asset.entity.sys.SysUser;
import com.asset.vo.sys.SysUserVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface SysUserService extends IService<SysUser> {
    PageResult<SysUserVO> pageUsers(SysUserQueryDTO query);

    SysUserVO getUserDetail(Long id);

    void createUser(SysUserCreateDTO dto);

    void updateUser(Long id, SysUserUpdateDTO dto);

    void disableUser(Long id);

    void resetPassword(Long id);

    void updateStatus(Long id, SysUserStatusDTO dto);
}
