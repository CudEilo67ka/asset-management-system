package com.asset.service.sys;

import com.asset.dto.sys.SysDeptDTO;
import com.asset.entity.sys.SysDept;
import com.asset.vo.sys.SysDeptVO;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface SysDeptService extends IService<SysDept> {
    List<SysDeptVO> treeDepts();

    void createDept(SysDeptDTO dto);

    void updateDept(Long id, SysDeptDTO dto);

    void deleteDept(Long id);
}
