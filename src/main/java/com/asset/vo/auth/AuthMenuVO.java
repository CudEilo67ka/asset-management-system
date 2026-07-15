package com.asset.vo.auth;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class AuthMenuVO {
    private Long menuId;

    private Long parentId;

    private String menuName;

    private Integer menuType;

    private String path;

    private String component;

    private String perms;

    private String icon;

    private Integer sortOrder;

    private List<AuthMenuVO> children = new ArrayList<>();
}
