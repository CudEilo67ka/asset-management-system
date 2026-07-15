package com.asset.service.sys;

import com.asset.common.PageResult;
import com.asset.dto.sys.SysLogLoginQueryDTO;
import com.asset.entity.sys.SysLogLogin;
import com.asset.vo.sys.SysLogLoginVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface SysLogLoginService extends IService<SysLogLogin> {
    PageResult<SysLogLoginVO> pageLogins(SysLogLoginQueryDTO query);
}
