package com.asset.service.auth;

import com.asset.dto.auth.ChangePasswordDTO;
import com.asset.dto.auth.LoginDTO;
import com.asset.dto.auth.RegisterDTO;
import com.asset.security.LoginUser;
import com.asset.vo.auth.AuthUserInfoVO;
import com.asset.vo.auth.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

public interface AuthService {
    LoginVO login(LoginDTO dto, HttpServletRequest request);

    LoginVO register(RegisterDTO dto, HttpServletRequest request);

    AuthUserInfoVO getCurrentUserInfo();

    void changePassword(ChangePasswordDTO dto);

    LoginVO refresh();

    LoginUser loadLoginUser(Long userId);

    List<String> listPermissions(Long userId);
}
