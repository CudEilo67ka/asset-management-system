package com.asset.common.port;

public record DirectoryUser(Long userId, String username, String realName, Long deptId, Integer status) {
}