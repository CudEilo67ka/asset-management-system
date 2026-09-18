DELETE FROM `asset_import_row`
WHERE `batch_id` IN (
    SELECT `batch_id` FROM `asset_import_batch` WHERE `original_file_name` = 'mysql-ai-preview.xlsx'
);
DELETE FROM `asset_import_batch` WHERE `original_file_name` = 'mysql-ai-preview.xlsx';
DELETE FROM `asset_repair` WHERE `repair_id` BETWEEN 930001 AND 930099;
DELETE FROM `asset` WHERE `asset_id` BETWEEN 930001 AND 930099;