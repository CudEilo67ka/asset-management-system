package com.asset.util;

import com.asset.common.BusinessException;
import com.asset.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static Long currentUserId() {
        return currentLoginUser().getUserId();
    }

    public static String currentUsername() {
        return currentLoginUser().getUsername();
    }

    public static LoginUser currentLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(401, "未认证");
        }
        return loginUser;
    }
}
