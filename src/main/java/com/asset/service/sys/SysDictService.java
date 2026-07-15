package com.asset.service.sys;

import com.asset.dto.sys.SysDictDTO;
import com.asset.entity.sys.SysDict;
import com.asset.vo.sys.SysDictVO;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface SysDictService extends IService<SysDict> {
    List<SysDictVO> listByType(String type);

    void createDict(SysDictDTO dto);

    void updateDict(Long id, SysDictDTO dto);

    void deleteDict(Long id);
}
