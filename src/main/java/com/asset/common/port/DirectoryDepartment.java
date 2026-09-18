package com.asset.common.port;

public record DirectoryDepartment(Long deptId, String deptCode, String deptName, Long parentId, Integer status) {
}