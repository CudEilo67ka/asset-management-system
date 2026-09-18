DELETE FROM `asset_repair` WHERE `repair_id` BETWEEN 930001 AND 930099;
DELETE FROM `asset` WHERE `asset_id` BETWEEN 930001 AND 930099;

INSERT INTO `asset` (`asset_id`, `asset_code`, `asset_name`, `category_id`, `brand`, `model`, `unit`, `quantity`,
                     `unit_price`, `total_price`, `purchase_date`, `dept_id`, `user_id`, `status`, `original_value`,
                     `depreciation_method`, `useful_life`, `salvage_rate`, `accumulated_depreciation`, `remark`, `version`)
VALUES (930001, 'MYSQL-AI-QUALITY-930001', 'AI 数据质量异常资产', 920001, 'Test', 'Q1', '台', 1,
        100.00, 90.00, '2099-01-01', 920001, 920001, 1, 100.00,
        1, 36, 0.0500, 0.00, '增量 MySQL 数据质量场景', 0);

INSERT INTO `asset_repair` (`repair_id`, `repair_no`, `asset_id`, `user_id`, `fault_desc`, `status`, `repair_user`)
VALUES (930001, 'RP-MYSQL-AI-930001', 930001, 920001, '资产状态与维修单状态冲突', 2, 'AI 增量测试维修单位');