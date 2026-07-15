package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.UserApplyHistoryQueryDTO;
import com.asset.vo.asset.UserApplyHistoryVO;

public interface UserApplyHistoryService {
    PageResult<UserApplyHistoryVO> pageHistory(UserApplyHistoryQueryDTO query);
}
