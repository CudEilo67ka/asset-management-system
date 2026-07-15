ALTER TABLE `asset` ADD COLUMN `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本' AFTER `remark`;
ALTER TABLE `asset_apply` ADD COLUMN `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本' AFTER `asset_id`;

CREATE TABLE `asset_apply_item` (
    `item_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '申领明细ID',
    `apply_id` BIGINT NOT NULL COMMENT '申领ID',
    `asset_id` BIGINT NOT NULL COMMENT '分配资产ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`item_id`),
    UNIQUE KEY `uk_apply_asset` (`apply_id`, `asset_id`),
    KEY `idx_apply_id` (`apply_id`),
    KEY `idx_asset_id` (`asset_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产申领明细表';

CREATE TABLE `asset_import_batch` (
    `batch_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '批次ID',
    `batch_no` VARCHAR(32) NOT NULL COMMENT '批次号',
    `user_id` BIGINT NOT NULL COMMENT '创建用户ID',
    `original_file_name` VARCHAR(255) NOT NULL COMMENT '原文件名',
    `stored_file_path` VARCHAR(500) NULL COMMENT '存储路径',
    `file_hash` VARCHAR(64) NOT NULL COMMENT '文件SHA256',
    `status` VARCHAR(32) NOT NULL COMMENT '批次状态',
    `total_rows` INT NOT NULL DEFAULT 0 COMMENT '总行数',
    `valid_rows` INT NOT NULL DEFAULT 0 COMMENT '有效行数',
    `error_rows` INT NOT NULL DEFAULT 0 COMMENT '错误行数',
    `imported_rows` INT NOT NULL DEFAULT 0 COMMENT '已导入行数',
    `idempotency_key` VARCHAR(64) NULL COMMENT '确认幂等键',
    `result_message` VARCHAR(500) NULL COMMENT '执行结果',
    `expire_time` DATETIME NOT NULL COMMENT '过期时间',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`batch_id`),
    UNIQUE KEY `uk_batch_no` (`batch_no`),
    UNIQUE KEY `uk_import_idempotency` (`idempotency_key`),
    KEY `idx_import_user_status` (`user_id`, `status`),
    KEY `idx_import_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产导入批次表';

CREATE TABLE `asset_import_row` (
    `row_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '导入行ID',
    `batch_id` BIGINT NOT NULL COMMENT '批次ID',
    `row_no` INT NOT NULL COMMENT 'Excel行号',
    `raw_data` JSON NOT NULL COMMENT '原始数据',
    `normalized_data` JSON NULL COMMENT '标准化数据',
    `error_data` JSON NULL COMMENT '错误信息',
    `status` VARCHAR(16) NOT NULL COMMENT 'VALID或ERROR或IMPORTED',
    `asset_id` BIGINT NULL COMMENT '导入后资产ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`row_id`),
    UNIQUE KEY `uk_import_batch_row` (`batch_id`, `row_no`),
    KEY `idx_import_row_status` (`batch_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产导入行表';

CREATE TABLE `sys_backup_job` (
    `job_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '备份任务ID',
    `job_no` VARCHAR(32) NOT NULL COMMENT '任务号',
    `user_id` BIGINT NOT NULL COMMENT '创建用户ID',
    `status` VARCHAR(20) NOT NULL COMMENT '任务状态',
    `file_name` VARCHAR(255) NULL COMMENT '备份文件名',
    `file_path` VARCHAR(500) NULL COMMENT '备份文件路径',
    `file_size` BIGINT NULL COMMENT '文件大小',
    `checksum` VARCHAR(64) NULL COMMENT 'SHA256校验值',
    `error_message` VARCHAR(500) NULL COMMENT '失败原因',
    `started_time` DATETIME NULL COMMENT '开始时间',
    `finished_time` DATETIME NULL COMMENT '结束时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`job_id`),
    UNIQUE KEY `uk_backup_job_no` (`job_no`),
    KEY `idx_backup_status_time` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据库备份任务表';

CREATE TABLE `asset_event` (
    `event_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '事件ID',
    `asset_id` BIGINT NOT NULL COMMENT '资产ID',
    `event_type` VARCHAR(50) NOT NULL COMMENT '事件类型',
    `source_type` VARCHAR(50) NULL COMMENT '来源单据类型',
    `source_id` BIGINT NULL COMMENT '来源单据ID',
    `before_status` INT NULL COMMENT '变更前状态',
    `after_status` INT NULL COMMENT '变更后状态',
    `operator_id` BIGINT NULL COMMENT '操作人ID',
    `event_data` JSON NULL COMMENT '事件数据',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`event_id`),
    KEY `idx_asset_event_asset_time` (`asset_id`, `create_time`),
    KEY `idx_asset_event_source` (`source_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产生命周期事件表';

CREATE TABLE `sys_outbox_event` (
    `event_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '事件ID',
    `event_key` VARCHAR(64) NOT NULL COMMENT '事件唯一键',
    `aggregate_type` VARCHAR(50) NOT NULL COMMENT '聚合类型',
    `aggregate_id` VARCHAR(64) NOT NULL COMMENT '聚合ID',
    `event_type` VARCHAR(100) NOT NULL COMMENT '事件类型',
    `event_version` INT NOT NULL DEFAULT 1 COMMENT '事件版本',
    `payload` JSON NOT NULL COMMENT '事件载荷',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '发布状态',
    `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
    `next_retry_time` DATETIME NULL COMMENT '下次重试时间',
    `published_time` DATETIME NULL COMMENT '发布时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`event_id`),
    UNIQUE KEY `uk_outbox_event_key` (`event_key`),
    KEY `idx_outbox_status_retry` (`status`, `next_retry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='事务消息表';

CREATE TABLE `ai_session` (
    `session_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    `session_no` VARCHAR(32) NOT NULL COMMENT '会话号',
    `user_id` BIGINT NOT NULL COMMENT '所有者ID',
    `title` VARCHAR(200) NULL COMMENT '标题',
    `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '会话状态',
    `context_summary` TEXT NULL COMMENT '上下文摘要',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`session_id`),
    UNIQUE KEY `uk_ai_session_no` (`session_no`),
    KEY `idx_ai_session_user_time` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI会话表';

CREATE TABLE `ai_message` (
    `message_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `session_id` BIGINT NOT NULL COMMENT '会话ID',
    `run_id` BIGINT NULL COMMENT '运行ID',
    `role` VARCHAR(20) NOT NULL COMMENT '消息角色',
    `content` MEDIUMTEXT NOT NULL COMMENT '消息内容',
    `content_summary` VARCHAR(1000) NULL COMMENT '脱敏摘要',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`message_id`),
    KEY `idx_ai_message_session_time` (`session_id`, `create_time`),
    KEY `idx_ai_message_run` (`run_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI消息表';

CREATE TABLE `ai_run` (
    `run_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '运行ID',
    `run_no` VARCHAR(32) NOT NULL COMMENT '运行号',
    `session_id` BIGINT NOT NULL COMMENT '会话ID',
    `user_id` BIGINT NOT NULL COMMENT '运行用户ID',
    `model` VARCHAR(100) NULL COMMENT '模型名称',
    `status` VARCHAR(20) NOT NULL COMMENT '运行状态',
    `input_tokens` INT NULL COMMENT '输入Token',
    `output_tokens` INT NULL COMMENT '输出Token',
    `duration_ms` BIGINT NULL COMMENT '运行耗时',
    `error_code` VARCHAR(50) NULL COMMENT '错误码',
    `error_message` VARCHAR(500) NULL COMMENT '错误信息',
    `started_time` DATETIME NULL COMMENT '开始时间',
    `finished_time` DATETIME NULL COMMENT '结束时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`run_id`),
    UNIQUE KEY `uk_ai_run_no` (`run_no`),
    KEY `idx_ai_run_session_time` (`session_id`, `create_time`),
    KEY `idx_ai_run_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI运行表';

CREATE TABLE `ai_run_event` (
    `event_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '运行事件ID',
    `run_id` BIGINT NOT NULL COMMENT '运行ID',
    `sequence_no` INT NOT NULL COMMENT '序号',
    `event_type` VARCHAR(50) NOT NULL COMMENT '事件类型',
    `event_data` JSON NULL COMMENT '事件数据',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`event_id`),
    UNIQUE KEY `uk_ai_run_sequence` (`run_id`, `sequence_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI运行事件表';

CREATE TABLE `ai_plan` (
    `plan_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '计划ID',
    `plan_no` VARCHAR(32) NOT NULL COMMENT '计划号',
    `run_id` BIGINT NOT NULL COMMENT '来源运行ID',
    `user_id` BIGINT NOT NULL COMMENT '所有者ID',
    `plan_type` VARCHAR(50) NOT NULL COMMENT '计划类型',
    `risk_level` VARCHAR(20) NOT NULL COMMENT '风险等级',
    `status` VARCHAR(30) NOT NULL COMMENT '计划状态',
    `plan_data` JSON NOT NULL COMMENT '结构化计划',
    `data_versions` JSON NULL COMMENT '数据版本快照',
    `idempotency_key` VARCHAR(64) NOT NULL COMMENT '幂等键',
    `expire_time` DATETIME NOT NULL COMMENT '过期时间',
    `executed_time` DATETIME NULL COMMENT '执行时间',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`plan_id`),
    UNIQUE KEY `uk_ai_plan_no` (`plan_no`),
    UNIQUE KEY `uk_ai_plan_idempotency` (`idempotency_key`),
    KEY `idx_ai_plan_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI业务计划表';

CREATE TABLE `ai_tool_call` (
    `call_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '调用ID',
    `run_id` BIGINT NOT NULL COMMENT '运行ID',
    `plan_id` BIGINT NULL COMMENT '计划ID',
    `tool_name` VARCHAR(100) NOT NULL COMMENT '工具名称',
    `risk_level` VARCHAR(20) NOT NULL COMMENT '风险等级',
    `input_summary` TEXT NULL COMMENT '脱敏输入摘要',
    `output_summary` TEXT NULL COMMENT '脱敏输出摘要',
    `status` VARCHAR(20) NOT NULL COMMENT '调用状态',
    `duration_ms` BIGINT NULL COMMENT '耗时',
    `error_message` VARCHAR(500) NULL COMMENT '错误信息',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`call_id`),
    KEY `idx_ai_tool_run` (`run_id`),
    KEY `idx_ai_tool_name_time` (`tool_name`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI工具调用表';

INSERT INTO `sys_menu` (`menu_name`, `menu_type`, `perms`, `sort_order`, `status`) VALUES
('AI助手使用', 3, 'ai:assistant:use', 60, 1),
('AI计划执行', 3, 'ai:plan:execute', 61, 1),
('AI导入分析', 3, 'ai:import:analyze', 62, 1),
('AI审计查看', 3, 'ai:audit:view', 63, 1);
