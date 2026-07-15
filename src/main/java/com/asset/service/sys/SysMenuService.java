package com.asset.service.sys;

import com.asset.dto.sys.SysMenuDTO;
import com.asset.entity.sys.SysMenu;
import com.asset.vo.sys.SysMenuVO;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface SysMenuService extends IService<SysMenu> {
    List<SysMenuVO> treeMenus();

    void createMenu(SysMenuDTO dto);

    void updateMenu(Long id, SysMenuDTO dto);

    void deleteMenu(Long id);
}
