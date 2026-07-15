package com.asset.vo.auth;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class AuthUserInfoVO {
    private Long userId;

    private String username;

    private String realName;

    private String phone;

    private String email;

    private Long deptId;

    private String deptName;

    private LocalDateTime loginTime;

    private List<String> roleCodes = new ArrayList<>();

    private List<String> roleNames = new ArrayList<>();

    private List<AuthMenuVO> menus = new ArrayList<>();

    private List<String> permissions = new ArrayList<>();
}
