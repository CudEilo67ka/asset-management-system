-- v1.1 新增权限在 V2 创建时晚于 init.sql 的默认角色授权，需要为系统管理员补齐绑定。
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT r.`role_id`, m.`menu_id`
FROM `sys_role` r
JOIN `sys_menu` m ON m.`perms` IN (
    'ai:assistant:use',
    'ai:plan:execute',
    'ai:import:analyze',
    'ai:audit:view'
)
LEFT JOIN `sys_role_menu` rm
    ON rm.`role_id` = r.`role_id`
    AND rm.`menu_id` = m.`menu_id`
WHERE r.`role_code` = 'ROLE_ADMIN'
  AND rm.`id` IS NULL;
