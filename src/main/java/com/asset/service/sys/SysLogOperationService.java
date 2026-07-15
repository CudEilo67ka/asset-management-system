package com.asset.service.sys;

import com.asset.common.PageResult;
import com.asset.dto.sys.SysLogOperationQueryDTO;
import com.asset.entity.sys.SysLogOperation;
import com.asset.vo.sys.SysLogOperationVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface SysLogOperationService extends IService<SysLogOperation> {
    PageResult<SysLogOperationVO> pageOperations(SysLogOperationQueryDTO query);
}
