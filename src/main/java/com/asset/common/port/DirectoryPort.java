package com.asset.common.port;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface DirectoryPort {
    DirectoryUser findUser(Long userId);

    List<Long> findUserIdsByKeyword(String keyword);

    Map<Long, DirectoryUser> findUsersByIds(Collection<Long> userIds);

    DirectoryDepartment findDepartment(Long deptId);

    List<Long> findDepartmentIdsByKeyword(String keyword);

    Map<Long, DirectoryDepartment> findDepartmentsByIds(Collection<Long> deptIds);

    List<DirectoryDepartment> findAllDepartments();
}